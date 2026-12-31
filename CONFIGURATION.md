# Configuration

The NeoForge server config is called `msze_insomnia-server.toml`. Make changes on the host when playing multiplayer. The numbers below are the defaults in 1.3.1.

| Section | Defaults |
|---|---|
| `clock` | Gradual sleep on. The Overworld advances by 18 world ticks per server tick during the accelerated night. Countdown messages refresh every 20 server ticks. |
| `insomnia` | An 8% starting chance of trouble falling asleep, capped at 65% after stress. Close calls and deaths add stress, and the stored stress halves after 36,000 server ticks. |
| `spontaneousWake` | A separate 12% chance of one unplanned wake-up per eligible night. A wake can prevent sleep temporarily or until dawn. |
| `recovery` | Restores one heart per 80 server ticks while asleep, up to half of maximum health restored in one session. |
| `integration` | Checks `contagion:infection` and `contagion:infectious` when those effects exist. Comforts timer preservation is enabled when Comforts is installed. |
| `feedback` | Action-bar messages and sleep advancements are enabled. |

For a time-lapse-only setup, set `insomnia.enabled` and `spontaneousWake.enabled` to false. You can also turn off `recovery.enabled` if you want the vanilla health behavior.

For modpacks, add status-effect IDs to `integration.infectionEffects`. Unknown IDs are ignored. A mod can register an infection check or a horde provider using the public methods in [InsomniaHooks](src/main/java/msze/sleep/api/InsomniaHooks.java). The horde provider answers whether a scheduled horde is due on the following Overworld day. Players wake early only when this hook reports a horde and `clock.hordeEarlyWake` is enabled.
