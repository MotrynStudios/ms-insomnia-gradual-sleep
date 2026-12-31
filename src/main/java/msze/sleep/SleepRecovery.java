package msze.sleep;

import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.WeakHashMap;

/** Tracks healing in server ticks, independently of the faster daylight clock. */
final class SleepRecovery {

    private static final Map<ServerPlayer, SleepRecovery> sessions = new WeakHashMap<>();
    private int ticks;
    private float restored;

    static void tick(ServerPlayer player, boolean sleeping) {
        if (!InsomniaConfig.RECOVERY.get() || !sleeping || !player.isAlive()) {
            sessions.remove(player);
            return;
        }
        var session = sessions.computeIfAbsent(player, ignored -> new SleepRecovery());
        float before = player.getHealth();
        float amount = session.nextAmount(player.getMaxHealth(), before);
        if (amount > 0) {
            player.heal(amount);
            session.record(Math.max(0, player.getHealth() - before));
        }
    }

    float nextAmount(float maximum, float current) {
        if (++ticks % InsomniaConfig.HEAL_INTERVAL.get() != 0) return 0;
        // Health is measured in half-hearts. Two health points equal one heart.
        return Math.max(0, Math.min(InsomniaConfig.HEAL_AMOUNT.get().floatValue(), Math.min(maximum - current, maximum * InsomniaConfig.HEAL_CAP.get().floatValue() - restored)));
    }

    void record(float actual) {
        restored += actual;
    }
}
