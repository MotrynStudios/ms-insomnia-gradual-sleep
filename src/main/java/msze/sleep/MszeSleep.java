package msze.sleep;

import com.mojang.logging.LogUtils;
import msze.sleep.api.InsomniaHooks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IEntityExtension;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod("msze_sleep")
public final class MszeSleep {
    private static final String STATE = "msze_sleep";
    public static final long DAY_TICKS = 24_000;
    private static final int NIGHT_MODEL = 2;

    public MszeSleep(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, InsomniaConfig.SPEC, "msze_insomnia-server.toml");
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MszeSleep::onBedAttempt);
        NeoForge.EVENT_BUS.addListener(MszeSleep::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(MszeSleep::onDamage);
        NeoForge.EVENT_BUS.addListener(MszeSleep::onClone);
    }

    private static CompoundTag state(ServerPlayer player) {
        var data = ((IEntityExtension)player).getPersistentData();
        if (!data.contains(STATE)) data.put(STATE, new CompoundTag());
        return data.getCompound(STATE);
    }

    static boolean tracksPlayer(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    static boolean inNight(long time) {
        long phase = Math.floorMod(time, DAY_TICKS);
        return phase >= InsomniaConfig.START.get() && phase < InsomniaConfig.DAWN.get();
    }

    public static void message(ServerPlayer player, String content) {
        if (InsomniaConfig.MESSAGES.get()) player.displayClientMessage(Component.literal(content), true);
    }

    public static void debug(String detail) {
        if (InsomniaConfig.DEBUG.get()) LogUtils.getLogger().info("[MS Insomnia & Gradual Sleep] {}",detail);
    }

    private static double stress(CompoundTag state, long now) {
        long elapsed = Math.max(0, now-state.getLong("StressUpdatedAt"));
        return state.getDouble("Stress") * Math.pow(0.5, (double) elapsed / InsomniaConfig.HALF_LIFE.get());
    }

    private static void addStress(CompoundTag state, long now, double amount) {
        state.putDouble("Stress", Math.min(1, stress(state,now)+amount));
        state.putLong("StressUpdatedAt",now);
    }

    private static void recordCriticalHealth(ServerPlayer player, CompoundTag state) {
        if (player.getHealth() > player.getMaxHealth() * InsomniaConfig.CRITICAL.get()) {
            state.remove("CriticalEpisode");
            return;
        }
        if (state.getBoolean("CriticalEpisode")) return;
        state.putBoolean("CriticalEpisode",true);
        long now = player.serverLevel().getGameTime();
        if (now < state.getLong("NextCriticalIncident")) return;
        state.putLong("NextCriticalIncident",now+InsomniaConfig.CRITICAL_COOLDOWN.get());
        addStress(state,now,InsomniaConfig.CRITICAL_STRESS.get());
    }

    private static void onDamage(LivingDamageEvent.Post event) {
        if (InsomniaConfig.INSOMNIA.get() && event.getEntity() instanceof ServerPlayer player && tracksPlayer(player)) {
            recordCriticalHealth(player,state(player));
        }
    }

    private static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getOriginal() instanceof ServerPlayer source)) return;
        var old = ((IEntityExtension)source).getPersistentData();
        if (old.contains(STATE)) ((IEntityExtension)player).getPersistentData().put(STATE,old.getCompound(STATE).copy());
        if (!event.isWasDeath() || player.isCreative() || player.isSpectator()) return;
        if (InsomniaConfig.INSOMNIA.get()) addStress(state(player),player.serverLevel().getGameTime(),InsomniaConfig.DEATH_STRESS.get());
        if (InsomniaConfig.COMFORTS.get() && ModList.get().isLoaded("comforts")) ComfortsIntegration.preserveTimers(source,player);
    }

    private static boolean infected(ServerPlayer player) {
        if (!InsomniaConfig.INFECTION.get()) return false;
        if (InsomniaHooks.hasInfection(player)) return true;
        for (var effect : player.getActiveEffects()) {
            var key = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
            if (key != null && InsomniaConfig.EFFECTS.get().contains(key.toString())) return true;
        }
        return false;
    }

    private static long dawn(long night) {
        return night * DAY_TICKS + InsomniaConfig.DAWN.get();
    }

    static int inclusive(RandomSource random,int a,int b) {
        int min = Math.min(a,b);
        return min + random.nextInt(Math.abs(a-b)+1);
    }

    static long blockedUntil(long now,long morning,int duration,boolean fullNight) {
        return fullNight ? morning : Math.min(morning,now+duration);
    }

    private static void rollNight(ServerPlayer player, CompoundTag state, long now, long night) {
        state.putLong("Night",night);
        state.putInt("NightModel",NIGHT_MODEL);
        state.remove("BlockedUntil");
        state.remove("WakeAt");
        state.remove("WakeRolled");
        NightThoughts.reset(state);
        if (!InsomniaConfig.INSOMNIA.get()) return;
        double chance = Math.min(InsomniaConfig.CAP.get(),InsomniaConfig.BASE.get()+stress(state,player.serverLevel().getGameTime()));
        if (player.getRandom().nextDouble() >= chance) {
            debug(player.getScoreboardName()+" can sleep on night "+night);
            return;
        }
        boolean full = player.getRandom().nextDouble() < InsomniaConfig.FULL_BLOCK.get();
        long deadline = blockedUntil(now,dawn(night),inclusive(player.getRandom(),InsomniaConfig.BLOCK_MIN.get(),InsomniaConfig.BLOCK_MAX.get()),full);
        state.putLong("BlockedUntil",deadline);
        debug(player.getScoreboardName()+" initially blocked until "+deadline+(full?" (dawn)":" (temporary)"));
    }

    private static void onBedAttempt(CanPlayerSleepEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !tracksPlayer(player) || event.getProblem()!=null) return;
        if (infected(player)) {
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            message(player,InsomniaConfig.ILL_TEXT.get());
            return;
        }
        if (!player.serverLevel().dimension().equals(Level.OVERWORLD)) return;
        long now = player.serverLevel().getDayTime();
        if (!inNight(now)) return;
        long night = Math.floorDiv(now,DAY_TICKS);
        var state = state(player);
        if (state.getInt("NightModel")!=NIGHT_MODEL || state.getLong("Night")!=night) rollNight(player,state,now,night);
        if (now < state.getLong("BlockedUntil")) {
            SurvivalAdvancements.recordInsomnia(player,state,night);
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            message(player,NightThoughts.choose(state,player.getRandom()));
            return;
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !tracksPlayer(player)) return;
        var level=player.serverLevel();
        boolean overworld=level.dimension().equals(Level.OVERWORLD);
        boolean sleeping=player.isSleeping();
        long time=level.getDayTime();
        var state=state(player);
        if (overworld && InsomniaConfig.ACHIEVEMENTS.get()) SurvivalAdvancements.observeNight(player,state,time);
        if (player.tickCount % 20 == 0 && InsomniaConfig.INSOMNIA.get()) {
            recordCriticalHealth(player,state);
            if (InsomniaConfig.CAP.get() > 0 && InsomniaConfig.BASE.get()+stress(state,level.getGameTime()) >= InsomniaConfig.CAP.get()) {
                SurvivalAdvancements.award(player,"maximum_insomnia");
            }
        }
        if (sleeping && infected(player)) {
            player.stopSleepInBed(true,true);
            message(player,InsomniaConfig.ILL_TEXT.get());
            sleeping=false;
        }
        SleepRecovery.tick(player,sleeping && overworld);
        if (!sleeping || !overworld || !inNight(time)) return;
        long night=Math.floorDiv(time,DAY_TICKS);
        if (state.getInt("NightModel")!=NIGHT_MODEL || state.getLong("Night")!=night) rollNight(player,state,time,night);
        if (time < state.getLong("BlockedUntil")) {
            SurvivalAdvancements.recordInsomnia(player,state,night);
            player.stopSleepInBed(true,true);
            message(player,NightThoughts.choose(state,player.getRandom()));
            return;
        }
        if (!InsomniaConfig.SPONTANEOUS.get()) return;
        if (!state.getBoolean("WakeRolled")) {
            state.putBoolean("WakeRolled",true);
            long remaining=dawn(night)-time;
            if (remaining>1 && player.getRandom().nextDouble() < InsomniaConfig.WAKE_CHANCE.get()) {
                int fraction=inclusive(player.getRandom(),InsomniaConfig.WAKE_MIN.get(),InsomniaConfig.WAKE_MAX.get());
                state.putLong("WakeAt",time+Math.max(1,remaining*fraction/100));
            }
        }
        if (!state.contains("WakeAt") || time < state.getLong("WakeAt")) return;
        state.remove("WakeAt");
        boolean full=player.getRandom().nextDouble() < InsomniaConfig.WAKE_FULL.get();
        int wait=inclusive(player.getRandom(),InsomniaConfig.WAIT_MIN.get(),InsomniaConfig.WAIT_MAX.get());
        state.putLong("BlockedUntil",blockedUntil(time,dawn(night),wait,full));
        SurvivalAdvancements.recordInsomnia(player,state,night);
        SurvivalAdvancements.award(player,"spontaneous_wake");
        player.stopSleepInBed(true,true);
        message(player,InsomniaConfig.WAKE_TEXT.get() + (full ? " Sleep will have to wait until dawn." : " You might be able to sleep again in a few minutes."));
        debug(player.getScoreboardName()+" woke spontaneously; blocked until "+state.getLong("BlockedUntil"));
    }
}
