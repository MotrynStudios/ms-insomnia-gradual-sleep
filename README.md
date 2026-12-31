# MS Insomnia & Gradual Sleep

I wanted sleep in Minecraft to feel like a night was actually passing. When enough players are in deep sleep, the Overworld clock speeds up. You can watch the sky change and see how long is left until dawn.

## What it adds

- Gradual sleep that respects Minecraft's sleeping percentage rule.
- Insomnia after stressful events such as close calls and deaths. Stress fades with time, and a rough night can delay sleep or keep you up until dawn.
- A separate chance to wake up partway through an ordinary night.
- Configurable health recovery and sleep advancements. You can turn off insomnia and spontaneous wake-ups independently and keep the time-lapse.

## Install

Use Java 21, Minecraft 1.21.1, and NeoForge 21.1.268 or later in the 21.1 series. Put the JAR from [Releases](https://github.com/MotrynStudios/ms-insomnia-gradual-sleep/releases) in the `mods` folder. For the supported multiplayer setup, install the same version on the server and clients.

The mod runs on its own. Here is what becomes available when you install compatible add-ons or run it in a modpack.

| Optional integration | What it does |
|---|---|
| Comforts 9.0.5 through 9.x | Preserves Comforts sleep timers after death when enabled. |
| Contagion | Can prevent sleep when a configured infection effect is active. Pack makers can also configure other status-effect IDs. |
| Undead Nights via a horde provider | A provider such as MSZE Tweaks and Fixes can report that a horde is due the next day and wake sleepers early. Undead Nights alone supplies no warning provider to this mod. |

Edit `msze_insomnia-server.toml` for the time-lapse speed, insomnia and wake-up odds, healing limits, integration toggles and feedback. See [CONFIGURATION.md](CONFIGURATION.md) for details.

## Build and contribute

Build with JDK 21 and Gradle 8.13 using `gradle build`. The build resolves NeoForge and the compile-only Comforts API. The JAR is written to `build/libs/`.

Use [Issues](https://github.com/MotrynStudios/ms-insomnia-gradual-sleep/issues) for reproducible bugs and [Discussions](https://github.com/MotrynStudios/ms-insomnia-gradual-sleep/discussions) for questions or ideas. See [CONTRIBUTING.md](CONTRIBUTING.md) for what to include with a report.

The code and documentation are [MIT licensed](LICENSE). [Artwork terms](ARTWORK.md) cover the project icon and studio branding.
