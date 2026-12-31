package msze.sleep.mixin;

import msze.sleep.MszeSleep;
import msze.sleep.InsomniaConfig;
import msze.sleep.api.InsomniaHooks;
import msze.sleep.SurvivalAdvancements;

import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(ServerLevel.class)
abstract class GradualSleep {
    @Unique private long msze$wakeTime;
    @Unique private boolean msze$syncClock;
    @Unique private boolean msze$runningTimelapse;
    @Unique private long msze$finishMorning;

    // Keep the game's percentage, deep-sleep and spectator checks. Vanilla still wakes
    // the group and handles weather when the accelerated clock reaches dawn.
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
    private boolean msze$advanceNight(SleepStatus status, int percentage, List<ServerPlayer> players) {
        msze$wakeTime = 0;
        msze$syncClock = false;
        if (!status.areEnoughDeepSleeping(percentage, players)) {
            msze$runningTimelapse = false;
            return false;
        }
        ServerLevel level = (ServerLevel) (Object) this;
        if (!InsomniaConfig.GRADUAL.get() || !level.dimension().equals(Level.OVERWORLD)) return true;
        if (!level.tickRateManager().runsNormally() || !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            return false;
        }
        long now = level.getDayTime();
        long phase = Math.floorMod(now, MszeSleep.DAY_TICKS);
        // Comforts hammocks use the daytime path. Leave that path to the original sleep handler.
        if (phase < InsomniaConfig.START.get()) return phase < 12_000;
        if (phase >= InsomniaConfig.DAWN.get()) {
            msze$wakeTime = now;
            return true;
        }
        if (!msze$runningTimelapse) MszeSleep.debug("Gradual sleep started at world time " + now);
        msze$runningTimelapse = true;
        long remaining = InsomniaConfig.DAWN.get() - phase;
        msze$syncClock = true;
        if (InsomniaConfig.HORDE_WAKE.get() && remaining <= InsomniaConfig.PREPARATION.get() * InsomniaConfig.SPEED.get() && InsomniaHooks.hordeDueTomorrow(level)) {
            msze$wakeTime = now;
            msze$finishMorning = now + remaining;
            for (ServerPlayer player : players) {
                if (player.isSleeping()) {
                    SurvivalAdvancements.award(player, "horde_wake");
                    MszeSleep.message(player, InsomniaConfig.HORDE_TEXT.get());
                }
            }
            return true;
        }
        if (remaining <= InsomniaConfig.SPEED.get()) {
            msze$wakeTime = now + remaining;
            for (ServerPlayer player : players) {
                if (player.isSleeping()) MszeSleep.message(player, InsomniaConfig.DAWN_TEXT.get());
            }
            return true;
        }
        // tickTime adds one more tick after this check.
        level.setDayTime(now + InsomniaConfig.SPEED.get() - 1);
        if (level.getGameTime() % InsomniaConfig.COUNTDOWN.get() == 0) {
            long seconds = (remaining + InsomniaConfig.SPEED.get() * 20 - 1) / (InsomniaConfig.SPEED.get() * 20);
            for (ServerPlayer player : players) {
                if (player.isSleeping()) {
                    MszeSleep.message(player, InsomniaConfig.COUNTDOWN_TEXT.get().replace("{seconds}", Long.toString(seconds)));
                }
            }
        }
        return false;
    }

    // The normal once-per-second clock packet makes an accelerated sky jump.
    // Send the final time for each accelerated tick to everyone in this dimension.
    @Inject(method = "tickTime", at = @At("TAIL"))
    private void msze$syncSleepTime(CallbackInfo callback) {
        ServerLevel level = (ServerLevel) (Object) this;
        // The group is awake, but the last few seconds of the timelapse still run.
        if (msze$finishMorning > 0) {
            if (!level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)
                    || !level.tickRateManager().runsNormally() || level.getDayTime() >= msze$finishMorning) {
                msze$finishMorning = 0;
            } else {
                level.setDayTime(Math.min(msze$finishMorning, level.getDayTime() + InsomniaConfig.SPEED.get() - 1));
                msze$syncClock = true;
                if (level.getDayTime() >= msze$finishMorning) msze$finishMorning = 0;
            }
        }
        if (!msze$syncClock) return;
        msze$syncClock = false;
        var packet = new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(), true);
        for (ServerPlayer player : level.players()) player.connection.send(packet);
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"), index = 0)
    private long msze$finishAtDawn(long vanillaTime) {
        return msze$wakeTime == 0 ? vanillaTime : msze$wakeTime;
    }
}
