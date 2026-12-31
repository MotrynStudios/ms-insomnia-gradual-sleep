package msze.sleep;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class InsomniaConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue GRADUAL, HORDE_WAKE, MESSAGES, ACHIEVEMENTS, DEBUG;
    public static final ModConfigSpec.IntValue START, DAWN, SPEED, PREPARATION, COUNTDOWN;
    static final ModConfigSpec.BooleanValue INSOMNIA, SPONTANEOUS, RECOVERY, INFECTION, COMFORTS;
    static final ModConfigSpec.DoubleValue BASE, CAP, CRITICAL, CRITICAL_STRESS, DEATH_STRESS, FULL_BLOCK,
            WAKE_CHANCE, WAKE_FULL, HEAL_AMOUNT, HEAL_CAP, THOUGHT_CHANGE;
    static final ModConfigSpec.IntValue HALF_LIFE, CRITICAL_COOLDOWN, BLOCK_MIN, BLOCK_MAX,
            WAKE_MIN, WAKE_MAX, WAIT_MIN, WAIT_MAX, HEAL_INTERVAL, STREAK;
    static final ModConfigSpec.ConfigValue<List<? extends String>> EFFECTS;
    static final ModConfigSpec.ConfigValue<String> WAKE_TEXT, ILL_TEXT;
    public static final ModConfigSpec.ConfigValue<String> HORDE_TEXT, DAWN_TEXT, COUNTDOWN_TEXT;

    static {
        BUILDER.push("clock");
        GRADUAL = bool("gradualSleep",true,"Accelerate the Overworld clock while enough players are in deep sleep.");
        START = integer("nightStart",12449,12000,17000,"Start of the eligible night window, in world time.");
        DAWN = integer("dawn",23449,18000,23999,"End of the night window. Full-night blocks expire here.");
        SPEED = integer("sleepSpeed",18,2,100,"World ticks elapsed per server tick during accelerated sleep.");
        COUNTDOWN = integer("countdownIntervalTicks",20,1,200,"Server ticks between countdown updates.");
        HORDE_WAKE = bool("hordeEarlyWake",true,"Wake early when an optional integration reports a horde for tomorrow.");
        PREPARATION = integer("hordePreparationTicks",70,1,600,"Server ticks of accelerated sleep reserved before dawn for a scheduled horde warning.");
        BUILDER.pop().push("insomnia");
        INSOMNIA = bool("enabled",true,"Roll once each night for trouble initially falling asleep.");
        BASE = decimal("baselineDisturbanceChance",.08,0,1,"Initial-block probability before stress.");
        CAP = decimal("maximumDisturbanceChance",.65,0,1,"Upper limit for the stress-adjusted initial-block probability.");
        CRITICAL = decimal("criticalHealthFraction",.20,.01,1,"Health fraction at or below which a new critical-health episode adds stress.");
        CRITICAL_STRESS = decimal("disturbancePerCriticalIncident",.17,0,1,"Stress added for a new critical-health episode.");
        DEATH_STRESS = decimal("disturbancePerDeath",.24,0,1,"Stress added on death.");
        HALF_LIFE = integer("recoveryHalfLifeTicks",36000,20,2400000,"Server ticks for stored stress to halve.");
        CRITICAL_COOLDOWN = integer("criticalIncidentCooldownTicks",1200,0,2400000,"Minimum server ticks between critical-health stress additions.");
        FULL_BLOCK = decimal("fullNightBlockChance",.30,0,1,"Conditional probability that an initial insomnia block lasts until dawn.");
        BLOCK_MIN = integer("temporaryBlockMinWorldTicks",2400,1,24000,"Minimum world ticks before retrying a temporary initial block.");
        BLOCK_MAX = integer("temporaryBlockMaxWorldTicks",5400,1,24000,"Maximum world ticks before retrying a temporary initial block.");
        THOUGHT_CHANGE = decimal("changeThoughtOnRetryChance",.01,0,1,"Chance to swap the nightly thought once when retrying a blocked bed.");
        BUILDER.pop().push("spontaneousWake");
        SPONTANEOUS = bool("enabled",true,"Independently roll for one unexplained wake per night after a valid bed entry.");
        WAKE_CHANCE = decimal("chance",.12,0,1,"Chance per eligible night for a spontaneous wake-up. No infection, horde or stress is needed.");
        WAKE_MIN = integer("earliestPercentOfRemainingNight",25,1,99,"Earliest percentage of the night remaining when the player first tries to sleep.");
        WAKE_MAX = integer("latestPercentOfRemainingNight",70,1,99,"Latest percentage of the night remaining when the player first tries to sleep.");
        WAKE_FULL = decimal("stayAwakeUntilDawnChance",.30,0,1,"Conditional probability the spontaneous wake prevents sleep until dawn.");
        WAIT_MIN = integer("retryMinWorldTicks",2400,1,24000,"Minimum world ticks before a retry after a temporary wake block. 2400 is two minutes at normal speed.");
        WAIT_MAX = integer("retryMaxWorldTicks",4800,1,24000,"Maximum world ticks before a retry after a temporary wake block. 4800 is four minutes at normal speed.");
        BUILDER.pop().push("recovery");
        RECOVERY = bool("enabled",true,"Restore health while asleep.");
        HEAL_INTERVAL = integer("healIntervalTicks",80,1,24000,"Server ticks between sleep healing pulses.");
        HEAL_AMOUNT = decimal("healthPerPulse",2,0,1000,"Health points restored per pulse. Two points equal one heart.");
        HEAL_CAP = decimal("maximumHealthFractionRestored",.5,0,1,"Maximum fraction of total health restored in a single sleep session.");
        BUILDER.pop().push("integration");
        INFECTION = bool("infectionBlocksSleep",true,"Check configured status effects or an optional mod integration before allowing sleep.");
        EFFECTS = BUILDER.comment("Status effect registry IDs that prevent sleep. Unknown IDs are ignored.").defineListAllowEmpty(
                "infectionEffects", () -> List.of("contagion:infection","contagion:infectious"),
                () -> "minecraft:poison", value -> value instanceof String id && net.minecraft.resources.ResourceLocation.tryParse(id) != null);
        COMFORTS = bool("preserveComfortsTimersAfterDeath",true,"Keep Comforts sleep timers after death when a compatible Comforts release is present.");
        BUILDER.pop().push("feedback");
        MESSAGES = bool("actionBarMessages",true,"Show sleep feedback in the action bar.");
        ACHIEVEMENTS = bool("awardAdvancements",true,"Track and award MS Insomnia & Gradual Sleep advancements.");
        STREAK = integer("insomniaFreeNights",7,1,365,"Consecutive observed nights without a disturbance needed for the clean-night advancement.");
        DEBUG = bool("debugSleepDecisions",false,"Log each nightly roll and whether the gradual sleep hook took control.");
        WAKE_TEXT = string("spontaneousWakeMessage","You woke up for no reason. Great.","Message shown on a spontaneous wake.");
        ILL_TEXT = string("infectionMessage","I'm feeling ill...","Message shown when an infection blocks sleep.");
        HORDE_TEXT = string("hordeMessage","You feel uneasy about tomorrow, so you get up early to prepare...","Early-wake message when a horde is expected.");
        DAWN_TEXT = string("dawnMessage","The sun rises.","Message at the natural end of accelerated sleep.");
        COUNTDOWN_TEXT = string("countdownMessage","Dawn in {seconds}s","Countdown template. {seconds} is replaced by the estimated seconds remaining.");
        SPEC = BUILDER.pop().build();
    }

    private InsomniaConfig() {}

    private static ModConfigSpec.BooleanValue bool(String name,boolean value,String comment){return BUILDER.comment(comment).define(name,value);}
    private static ModConfigSpec.IntValue integer(String name,int value,int min,int max,String comment){return BUILDER.comment(comment).defineInRange(name,value,min,max);}
    private static ModConfigSpec.DoubleValue decimal(String name,double value,double min,double max,String comment){return BUILDER.comment(comment).defineInRange(name,value,min,max);}
    private static ModConfigSpec.ConfigValue<String> string(String name,String value,String comment){return BUILDER.comment(comment).define(name,value);}
}
