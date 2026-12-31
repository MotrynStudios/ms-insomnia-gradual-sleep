package msze.sleep;


import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;


public final class SurvivalAdvancements {
    private static final String OBSERVED_NIGHT = "AchievementObservedNight";
    private static final String LAST_CLEAN_NIGHT = "AchievementLastCleanNight";
    private static final String INSOMNIA_NIGHT = "AchievementInsomniaNight";
    private static final String CLEAN_NIGHTS = "AchievementCleanNights";

    private SurvivalAdvancements() {}

    public static void award(ServerPlayer player, String id) {
        if (!InsomniaConfig.ACHIEVEMENTS.get() || !MszeSleep.tracksPlayer(player)) return;
        var location = ResourceLocation.fromNamespaceAndPath("msze", "milestones/" + id);
        var advancement = player.serverLevel().getServer().getAdvancements().get(location);
        if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
            player.getAdvancements().award(advancement, "milestone");
        }
    }

    static void observeNight(ServerPlayer player, CompoundTag data, long time) {
        if (!player.serverLevel().dimension().equals(Level.OVERWORLD)) return;
        if (updateCleanNights(data, time) >= InsomniaConfig.STREAK.get()) award(player, "seven_clean_nights");
    }

    // Observe a player during the night and credit it at dawn. A missed night
    // breaks the streak even when the player sleeps on the next tracked night.
    static int updateCleanNights(CompoundTag data, long time) {
        long night = Math.floorDiv(time, MszeSleep.DAY_TICKS);
        long phase = Math.floorMod(time, MszeSleep.DAY_TICKS);
        boolean inNight = phase >= InsomniaConfig.START.get() && phase < InsomniaConfig.DAWN.get();
        if (data.contains(OBSERVED_NIGHT)) {
            long observed = data.getLong(OBSERVED_NIGHT);
            if (observed > night || (observed == night && phase < InsomniaConfig.START.get())) {
                data.remove(OBSERVED_NIGHT);
                data.remove(LAST_CLEAN_NIGHT);
                data.remove(CLEAN_NIGHTS);
                data.remove(INSOMNIA_NIGHT);
            } else if (night > observed || phase >= InsomniaConfig.DAWN.get()) {
                data.remove(OBSERVED_NIGHT);
                boolean eligible = !data.contains(INSOMNIA_NIGHT) || data.getLong(INSOMNIA_NIGHT) != observed;
                if (eligible && (night == observed || night == observed + 1)) {
                    int streak = data.contains(LAST_CLEAN_NIGHT) && data.getLong(LAST_CLEAN_NIGHT) == observed - 1
                            ? data.getInt(CLEAN_NIGHTS) + 1 : 1;
                    data.putLong(LAST_CLEAN_NIGHT, observed);
                    data.putInt(CLEAN_NIGHTS, streak);
                    if (inNight) data.putLong(OBSERVED_NIGHT, night);
                    return streak;
                }
            }
        }
        if (inNight && (!data.contains(LAST_CLEAN_NIGHT) || data.getLong(LAST_CLEAN_NIGHT) != night)) {
            if (!data.contains(OBSERVED_NIGHT)) data.putLong(OBSERVED_NIGHT, night);
            if (data.contains(LAST_CLEAN_NIGHT) && night > data.getLong(LAST_CLEAN_NIGHT) + 1) {
                data.remove(CLEAN_NIGHTS);
            }
        }
        return 0;
    }

    static void recordInsomnia(ServerPlayer player, CompoundTag data, long night) {
        if (data.contains(INSOMNIA_NIGHT) && data.getLong(INSOMNIA_NIGHT) == night) return;
        data.putLong(INSOMNIA_NIGHT, night);
        data.remove(CLEAN_NIGHTS);
        award(player, "first_insomnia");
    }

}
