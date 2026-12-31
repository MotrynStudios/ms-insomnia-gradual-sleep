package msze.sleep.api;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class InsomniaHooks {
    private static final CopyOnWriteArrayList<Predicate<ServerLevel>> HORDES = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<Predicate<ServerPlayer>> INFECTIONS = new CopyOnWriteArrayList<>();

    private InsomniaHooks() {}

    /** Return true when a scheduled horde is due the following Overworld day. */
    public static void registerHordeWarning(Predicate<ServerLevel> provider) {
        HORDES.add(Objects.requireNonNull(provider));
    }

    /** Return true when this player currently has an infection that prevents sleep. */
    public static void registerInfection(Predicate<ServerPlayer> provider) {
        INFECTIONS.add(Objects.requireNonNull(provider));
    }

    public static boolean hordeDueTomorrow(ServerLevel level) {
        return HORDES.stream().anyMatch(provider -> provider.test(level));
    }

    public static boolean hasInfection(ServerPlayer player) {
        return INFECTIONS.stream().anyMatch(provider -> provider.test(player));
    }

}
