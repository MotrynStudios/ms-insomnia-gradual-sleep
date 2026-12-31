package msze.sleep;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

/** A nightly thought survives logouts and respawns with the rest of the sleep state. */
final class NightThoughts {
    private record Thought(String line, int weight) {}
    private static final Thought[] THOUGHTS = {
        new Thought("You find it hard to sleep tonight...", 24),
        new Thought("What if they break in?", 19),
        new Thought("The base isn't secure enough.", 15),
        new Thought("I'm afraid one of them will kill me in my sleep.", 12),
        new Thought("I can't sleep. They will kill me.", 11),
        new Thought("I don't like this bed.", 8),
        new Thought("PTSD catching up...", 5),
        new Thought("Maybe I should sort my chests before I go to sleep.", 3),
        new Thought("Did I lock the door?", 2),
        new Thought("I could've sworn I heard footsteps.", 1)
    };

    private NightThoughts() {}

    static void reset(CompoundTag state) {
        state.remove("Thought");
        state.remove("ChangedThought");
    }

    static String choose(CompoundTag state, RandomSource random) {
        int previous = state.contains("Thought") ? state.getInt("Thought") : -1;
        if (previous >= 0 && previous < THOUGHTS.length) {
            if (state.getBoolean("ChangedThought") || random.nextDouble() >= InsomniaConfig.THOUGHT_CHANGE.get()) {
                return THOUGHTS[previous].line();
            }
            state.putBoolean("ChangedThought", true);
        }
        int total = 0;
        for (int i = 0; i < THOUGHTS.length; i++) {
            if (i != previous) total += THOUGHTS[i].weight();
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < THOUGHTS.length; i++) {
            if (i == previous) continue;
            roll -= THOUGHTS[i].weight();
            if (roll < 0) {
                state.putInt("Thought", i);
                return THOUGHTS[i].line();
            }
        }
        throw new IllegalStateException("Invalid sleep message weights");
    }
}
