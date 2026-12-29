package local.feast;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public final class FeastConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    private static final List<String> DEFAULT_CLEANSE_BLACKLIST = List.of(
        "minecraft:bad_omen",
        "minecraft:levitation",
        "minecraft:hero_of_the_village"
    );

    private static final List<String> DEFAULT_HORROR_NAMESPACES = List.of(
        "the_knocker",
        "man",
        "cave_dweller",
        "apollyon",
        "the_obsessed",
        "anomaly",
        "eyesinthedarkness",
        "fathomless",
        "watching",
        "horror_element_mod",
        "weeping_angels",
        "sanitydim"
    );

    private static final List<String> DEFAULT_CAP_PIERCE_BLACKLIST = List.of();
    private static volatile String runtimePierceMode = "CAP_BYPASS";

    private static final List<String> DEFAULT_JUMPSCARE_DUMMY_ENTITIES = List.of(
        "the_knocker:knockerstalklooked"
    );

    private static final List<String> DEFAULT_BLOCKED_SOUND_PATTERNS = List.of(
        "eyesinthedarkness:mob.eyes.jumpscare",
        "eyesinthedarkness:mob.eyes.laugh",
        "man:jumpscare",
        "man:scream_loop",
        "man:spawn_",
        "man:long_whisper",
        "man:short_whisper",
        "apollyon:jumpscare_sound",
        "apollyon:fallen_jumpscare",
        "apollyon:small_jumpscare",
        "apollyon:gutteral_roar",
        "the_knocker:jumpscare",
        "the_knocker:knocker_stinger",
        "the_obsessed:nightmare_scare",
        "horror_element_mod:screamer",
        "horror_element_mod:kids_laughing",
        "watching:event.crash",
        "fathomless:entity.archbishop.scream",
        "born_in_chaos_v1:persecutor_scream",
        "born_in_chaos_v1:lifestealer_scream",
        "born_in_chaos_v1:stalker_roar",
        "born_in_chaos_v1:nightmare_stalker_roar",
        "cave_dweller:cavenoise_",
        "cave_dweller:chase_",
        "jumpscare",
        "screamer",
        "horror_shriek",
        "stinger"
    );

    private static final List<String> DEFAULT_BLOCKED_GUI_OVERLAY_PATTERNS = List.of(
        "eyesinthedarkness",
        "jumpscare",
        "screamer",
        "nightmare",
        "sanity_overlay"
    );

    private static final List<String> DEFAULT_BLOCKED_RENDER_LISTENER_PREFIXES = List.of(
        "apollyon.client.screens.TheFallenScaresOverlay",
        "net.mcreator.man.client.screens.JumpscareingameOverlay",
        "net.theobsessed.client.screens.ObsessedFlashOverlay",
        "net.theobsessed.procedures.RenderOverlayProcedure",
        "com.briknex.fathomless.client.screens.FlashOverlayOverlay",
        "mnightmares.client.MidnightNightmaresClient"
    );

    private static final List<String> DEFAULT_BLOCKED_TITLE_FONT_NAMESPACES = List.of(
        "watching"
    );

    static {
        var commonPair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = commonPair.getLeft();
        COMMON_SPEC = commonPair.getRight();

        var clientPair = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = clientPair.getLeft();
        CLIENT_SPEC = clientPair.getRight();
    }

    private FeastConfig() {}

    public static final class Common {
        public final ForgeConfigSpec.DoubleValue lifeBonusBase;
        public final ForgeConfigSpec.DoubleValue lifeBonusDivine;
        public final ForgeConfigSpec.DoubleValue shieldMultBase;
        public final ForgeConfigSpec.DoubleValue shieldMultDivine;
        public final ForgeConfigSpec.IntValue shieldRegenDelayTicks;
        public final ForgeConfigSpec.DoubleValue shieldRegenRate;
        public final ForgeConfigSpec.DoubleValue perHitCapBase;
        public final ForgeConfigSpec.DoubleValue perHitCapDivine;
        public final ForgeConfigSpec.DoubleValue windowCapBase;
        public final ForgeConfigSpec.DoubleValue windowCapDivine;
        public final ForgeConfigSpec.DoubleValue divineHealRate;
        public final ForgeConfigSpec.IntValue reviveCooldownBase;
        public final ForgeConfigSpec.IntValue reviveCooldownDivine;
        public final ForgeConfigSpec.IntValue reviveGraceBase;
        public final ForgeConfigSpec.IntValue reviveGraceDivine;

        public final ForgeConfigSpec.BooleanValue enableStackableHp;
        public final ForgeConfigSpec.DoubleValue worldFruitStackHp;
        public final ForgeConfigSpec.DoubleValue originFeastStackHp;
        public final ForgeConfigSpec.DoubleValue maxStackedHpBonus;
        public final ForgeConfigSpec.BooleanValue enableVanillaAbsorption;
        public final ForgeConfigSpec.IntValue absorptionDurationTicks;
        public final ForgeConfigSpec.IntValue absorptionAmplifierBase;
        public final ForgeConfigSpec.IntValue absorptionAmplifierDivine;
        public final ForgeConfigSpec.BooleanValue divineAutoRefreshAbsorption;

        public final ForgeConfigSpec.BooleanValue enableDivineFlight;
        public final ForgeConfigSpec.BooleanValue enableDivineNightVision;
        public final ForgeConfigSpec.IntValue divineSpeedAmplifier;
        public final ForgeConfigSpec.IntValue divineJumpAmplifier;
        public final ForgeConfigSpec.BooleanValue divineNoFallDamage;
        public final ForgeConfigSpec.DoubleValue divineStepHeightBonus;

        public final ForgeConfigSpec.BooleanValue allowShiftReconsume;
        public final ForgeConfigSpec.BooleanValue preserveArmorOnFullShieldBlock;
        public final ForgeConfigSpec.BooleanValue enableVoidRescue;
        public final ForgeConfigSpec.IntValue voidRescueSlowFallingTicks;
        public final ForgeConfigSpec.BooleanValue enableCleanse;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> cleanseBlacklist;
        public final ForgeConfigSpec.BooleanValue enableReviveSlowness;
        public final ForgeConfigSpec.DoubleValue reviveSlowRadius;
        public final ForgeConfigSpec.IntValue reviveSlowTicks;

        public final ForgeConfigSpec.BooleanValue enableInfinityGearUpgrade;
        public final ForgeConfigSpec.DoubleValue swordSweepRadiusBase;
        public final ForgeConfigSpec.DoubleValue swordSweepRadiusDivine;
        public final ForgeConfigSpec.DoubleValue swordSweepDamage;
        public final ForgeConfigSpec.DoubleValue swordShieldLeechBase;
        public final ForgeConfigSpec.DoubleValue swordShieldLeechDivine;
        public final ForgeConfigSpec.IntValue swordBeamCooldownTicks;
        public final ForgeConfigSpec.DoubleValue swordBeamRange;
        public final ForgeConfigSpec.DoubleValue swordBeamRadius;
        public final ForgeConfigSpec.DoubleValue swordBeamDamage;
        public final ForgeConfigSpec.BooleanValue swordAoeMode;
        public final ForgeConfigSpec.DoubleValue swordAoeRadius;
        public final ForgeConfigSpec.DoubleValue swordAoeDivineRadius;
        public final ForgeConfigSpec.IntValue swordAoeCooldownTicks;
        public final ForgeConfigSpec.DoubleValue chestplateReflectDamage;
        public final ForgeConfigSpec.DoubleValue chestplateReflectRange;
        public final ForgeConfigSpec.DoubleValue chestplateProjectileClearRange;
        public final ForgeConfigSpec.DoubleValue leggingsSpeedBonus;
        public final ForgeConfigSpec.DoubleValue bootsStepHeightBonus;

        public final ForgeConfigSpec.BooleanValue enableAntiScare;
        public final ForgeConfigSpec.BooleanValue antiScareWorksWithoutDish;
        public final ForgeConfigSpec.BooleanValue enableGenericAntiScareHeuristics;
        public final ForgeConfigSpec.BooleanValue defuseFromTheFogCrash;
        public final ForgeConfigSpec.BooleanValue clearVisionDebuffs;
        public final ForgeConfigSpec.BooleanValue restoreSanityInClarity;
        public final ForgeConfigSpec.BooleanValue enableAmbushRepel;
        public final ForgeConfigSpec.BooleanValue repelAllCloseHostiles;
        public final ForgeConfigSpec.DoubleValue ambushRepelTriggerRange;
        public final ForgeConfigSpec.DoubleValue ambushRepelTargetDistance;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> horrorEntityNamespaces;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> jumpscareDummyEntityIds;

        public final ForgeConfigSpec.BooleanValue enableInterdictionField;
        public final ForgeConfigSpec.BooleanValue repelWorksWithoutCarrier;
        public final ForgeConfigSpec.DoubleValue interdictionRadius;
        public final ForgeConfigSpec.DoubleValue interdictionBlockingRadius;
        public final ForgeConfigSpec.DoubleValue interdictionForce;
        public final ForgeConfigSpec.DoubleValue interdictionMaxPushSpeed;
        public final ForgeConfigSpec.BooleanValue reflectHostileProjectiles;
        public final ForgeConfigSpec.DoubleValue shieldShockwaveRadius;
        public final ForgeConfigSpec.DoubleValue shieldShockwaveDamage;
        public final ForgeConfigSpec.IntValue shieldShockwaveCooldownTicks;
        public final ForgeConfigSpec.DoubleValue shieldBlockLeechRatio;

        public final ForgeConfigSpec.BooleanValue enableCapPierce;
        public final ForgeConfigSpec.ConfigValue<String> capPierceMode;
        public final ForgeConfigSpec.DoubleValue capPierceRatio;
        public final ForgeConfigSpec.BooleanValue capPierceAllWeaponsWithOrigin;
        public final ForgeConfigSpec.DoubleValue capPierceMinShortfall;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> capPierceBossBlacklist;

        Common(ForgeConfigSpec.Builder b) {
            b.push("divinity");
            lifeBonusBase = b.comment("Max health added by World Fruit.").defineInRange("lifeBonusBase", 40.0, 0.0, 100000.0);
            lifeBonusDivine = b.comment("Max health added by Origin Feast (replaces base bonus).").defineInRange("lifeBonusDivine", 180.0, 0.0, 100000.0);
            shieldMultBase = b.comment("Shield capacity multiplier granted by Star Cake.").defineInRange("shieldMultBase", 2.0, 0.0, 1000.0);
            shieldMultDivine = b.comment("Shield capacity multiplier granted by Origin Feast.").defineInRange("shieldMultDivine", 5.0, 0.0, 1000.0);
            shieldRegenDelayTicks = b.comment("Ticks without taking damage before shield regeneration starts.").defineInRange("shieldRegenDelayTicks", 100, 0, 72000);
            shieldRegenRate = b.comment("Fraction of max shield regenerated per second.").defineInRange("shieldRegenRate", 0.10, 0.0, 1.0);
            perHitCapBase = b.comment("Per-hit HP damage cap ratio granted by Horizon Coffee.").defineInRange("perHitCapBase", 0.05, 0.0, 1.0);
            perHitCapDivine = b.comment("Per-hit HP damage cap ratio granted by Origin Feast.").defineInRange("perHitCapDivine", 0.025, 0.0, 1.0);
            windowCapBase = b.comment("Rolling 20-tick HP loss cap ratio granted by Horizon Coffee.").defineInRange("windowCapBase", 0.15, 0.0, 1.0);
            windowCapDivine = b.comment("Rolling 20-tick HP loss cap ratio granted by Origin Feast.").defineInRange("windowCapDivine", 0.08, 0.0, 1.0);
            divineHealRate = b.comment("Fraction of max health restored per second by Origin Feast.").defineInRange("divineHealRate", 0.05, 0.0, 1.0);
            reviveCooldownBase = b.comment("Revive cooldown in ticks for Wine of Yesterday.").defineInRange("reviveCooldownBase", 3600, 0, 720000);
            reviveCooldownDivine = b.comment("Revive cooldown in ticks for Origin Feast.").defineInRange("reviveCooldownDivine", 1200, 0, 720000);
            reviveGraceBase = b.comment("Invulnerability duration in ticks after revive for Wine of Yesterday.").defineInRange("reviveGraceBase", 100, 0, 72000);
            reviveGraceDivine = b.comment("Invulnerability duration in ticks after revive for Origin Feast.").defineInRange("reviveGraceDivine", 300, 0, 72000);
            enableStackableHp = b.comment("Allow repeated consumption of World Fruit and Origin Feast to permanently stack max health.").define("enableStackableHp", true);
            worldFruitStackHp = b.comment("Additional max health added on each repeat World Fruit consumption.").defineInRange("worldFruitStackHp", 40.0, 0.0, 10000.0);
            originFeastStackHp = b.comment("Additional max health added on each repeat Origin Feast consumption.").defineInRange("originFeastStackHp", 180.0, 0.0, 10000.0);
            maxStackedHpBonus = b.comment("Maximum extra stacked max health bonus allowed beyond base divinity bonus.").defineInRange("maxStackedHpBonus", 100000.0, 0.0, 1000000.0);
            enableVanillaAbsorption = b.comment("Grant vanilla Enchanted Golden Apple style Absorption hearts on eating life/shield/origin dishes and on revive.").define("enableVanillaAbsorption", true);
            absorptionDurationTicks = b.comment("Duration in ticks for vanilla Absorption effect (2400 ticks = 2 minutes).").defineInRange("absorptionDurationTicks", 2400, 100, 72000);
            absorptionAmplifierBase = b.comment("Absorption amplifier for base dishes (3 = Absorption IV = 16 yellow hearts, matching vanilla Enchanted Golden Apple).").defineInRange("absorptionAmplifierBase", 3, 0, 15);
            absorptionAmplifierDivine = b.comment("Absorption amplifier for Origin Feast (4 = Absorption V = 20 yellow hearts, a full row of 10 hearts).").defineInRange("absorptionAmplifierDivine", 4, 0, 15);
            divineAutoRefreshAbsorption = b.comment("Automatically refresh Origin Feast Absorption hearts after out-of-combat shield regen delay.").define("divineAutoRefreshAbsorption", true);
            b.pop();

            b.push("divineBuffs");
            enableDivineFlight = b.comment("Grant creative-style flight (abilities.mayfly) with Origin Feast (toggle with /divinity fly).").define("enableDivineFlight", true);
            enableDivineNightVision = b.comment("Grant continuous Night Vision with Origin Feast.").define("enableDivineNightVision", true);
            divineSpeedAmplifier = b.comment("Movement Speed amplifier for Origin Feast (1 = Speed II, -1 = disabled).").defineInRange("divineSpeedAmplifier", 1, -1, 10);
            divineJumpAmplifier = b.comment("Jump Boost amplifier for Origin Feast (1 = Jump Boost II, -1 = disabled).").defineInRange("divineJumpAmplifier", 1, -1, 10);
            divineNoFallDamage = b.comment("Cancel fall damage and clear fallDistance for Origin Feast.").define("divineNoFallDamage", true);
            divineStepHeightBonus = b.comment("Transient step height bonus granted by Origin Feast when Infinity Boots are not worn.").defineInRange("divineStepHeightBonus", 0.6, 0.0, 3.0);
            b.pop();

            b.push("mechanics");
            allowShiftReconsume = b.comment("Allow sneaking to re-consume already unlocked dishes for full HP & shield refill.").define("allowShiftReconsume", true);
            preserveArmorOnFullShieldBlock = b.comment("Cancel LivingHurtEvent when shield completely absorbs a hit so armor takes no durability loss.").define("preserveArmorOnFullShieldBlock", true);
            enableVoidRescue = b.comment("Teleport Origin Feast players out of the void to their respawn point or overworld spawn.").define("enableVoidRescue", true);
            voidRescueSlowFallingTicks = b.comment("Slow Falling ticks applied after void rescue.").defineInRange("voidRescueSlowFallingTicks", 100, 0, 1200);
            enableCleanse = b.comment("Allow Origin Feast to cleanse harmful status effects each second.").define("enableCleanse", true);
            cleanseBlacklist = b.comment("Effect registry IDs ignored by Origin Feast cleansing.")
                .defineListAllowEmpty(List.of("cleanseBlacklist"), () -> DEFAULT_CLEANSE_BLACKLIST, o -> o instanceof String s && !s.isBlank());
            enableReviveSlowness = b.comment("Apply heavy slowness to nearby enemies on Origin Feast revive.").define("enableReviveSlowness", true);
            reviveSlowRadius = b.comment("Radius for Origin Feast revive enemy slowness.").defineInRange("reviveSlowRadius", 16.0, 1.0, 64.0);
            reviveSlowTicks = b.comment("Duration in ticks for Origin Feast revive enemy slowness.").defineInRange("reviveSlowTicks", 100, 0, 1200);
            b.pop();

            b.push("infinityGear");
            enableInfinityGearUpgrade = b.comment("Enable in-place upgrades for AvaritiaNeo Infinity Sword and Infinity Armor.").define("enableInfinityGearUpgrade", true);
            swordSweepRadiusBase = b.comment("Sweep radius for Infinity Sword attacks.").defineInRange("swordSweepRadiusBase", 6.0, 1.0, 32.0);
            swordSweepRadiusDivine = b.comment("Sweep radius for Infinity Sword attacks with Origin Feast.").defineInRange("swordSweepRadiusDivine", 10.0, 1.0, 48.0);
            swordSweepDamage = b.comment("Damage dealt to nearby hostile mobs by Infinity Sword sweep.").defineInRange("swordSweepDamage", 10000.0, 0.0, 100000000.0);
            swordShieldLeechBase = b.comment("Shield fraction restored per hostile hit with Infinity Sword.").defineInRange("swordShieldLeechBase", 0.05, 0.0, 1.0);
            swordShieldLeechDivine = b.comment("Shield fraction restored per hostile hit with Infinity Sword and Origin Feast.").defineInRange("swordShieldLeechDivine", 0.10, 0.0, 1.0);
            swordBeamCooldownTicks = b.comment("Cooldown in ticks for Infinity Sword right-click judgment beam.").defineInRange("swordBeamCooldownTicks", 60, 0, 7200);
            swordBeamRange = b.comment("Range in blocks of the Infinity Sword judgment beam.").defineInRange("swordBeamRange", 24.0, 4.0, 64.0);
            swordBeamRadius = b.comment("Splash radius around the beam impact point.").defineInRange("swordBeamRadius", 6.0, 1.0, 24.0);
            swordBeamDamage = b.comment("Damage dealt to hostile mobs by the Infinity Sword judgment beam.").defineInRange("swordBeamDamage", 50000.0, 0.0, 100000000.0);
            swordAoeMode = b.comment("When true, Infinity Sword right-click unleashes a 360-degree Omni-Judgment AoE clearing all hostile and horror entities around the player (false = legacy forward beam).").define("swordAoeMode", true);
            swordAoeRadius = b.comment("Base radius in blocks of the 360-degree Omni-Judgment AoE.").defineInRange("swordAoeRadius", 28.0, 4.0, 128.0);
            swordAoeDivineRadius = b.comment("Radius in blocks of the 360-degree Omni-Judgment AoE with Origin Feast.").defineInRange("swordAoeDivineRadius", 40.0, 4.0, 128.0);
            swordAoeCooldownTicks = b.comment("Cooldown in ticks for the 360-degree Omni-Judgment AoE (15 ticks = 0.75s).").defineInRange("swordAoeCooldownTicks", 15, 0, 7200);
            chestplateReflectDamage = b.comment("Reflect damage dealt by Infinity Chestplate to hostile attackers.").defineInRange("chestplateReflectDamage", 1000.0, 0.0, 100000000.0);
            chestplateReflectRange = b.comment("Maximum distance to reflect damage with Infinity Chestplate.").defineInRange("chestplateReflectRange", 8.0, 1.0, 32.0);
            chestplateProjectileClearRange = b.comment("Radius around Infinity Chestplate wearer to clear hostile projectiles.").defineInRange("chestplateProjectileClearRange", 4.0, 1.0, 16.0);
            leggingsSpeedBonus = b.comment("Transient MULTIPLY_TOTAL movement speed bonus from Infinity Leggings.").defineInRange("leggingsSpeedBonus", 0.25, 0.0, 2.0);
            bootsStepHeightBonus = b.comment("Transient step height addition from Infinity Boots.").defineInRange("bootsStepHeightBonus", 0.6, 0.0, 3.0);
            b.pop();

            b.push("antiScare");
            enableAntiScare = b.comment("Master switch for the Clarity anti-jumpscare system.").define("enableAntiScare", true);
            antiScareWorksWithoutDish = b.comment("Allow anti-jumpscare protection even before drinking Clarity Tea or eating Origin Feast.").define("antiScareWorksWithoutDish", false);
            enableGenericAntiScareHeuristics = b.comment("Enable built-in horror mod rules and universal heuristics (scare effects, entities, dummy mobs, and scare menus) even when existing TOML lists are outdated.").define("enableGenericAntiScareHeuristics", true);
            defuseFromTheFogCrash = b.comment("Zero out From The Fog's ftf.crash scoreboard counter for protected players to stop forced look-at, title flash, and 666M particle lag.").define("defuseFromTheFogCrash", true);
            clearVisionDebuffs = b.comment("Clear Blindness, Darkness, and Nausea while Clarity shield is active.").define("clearVisionDebuffs", true);
            restoreSanityInClarity = b.comment("Keep Sanity: Descent Into Madness (sanitydim) sanity at 100% while Clarity shield is active.").define("restoreSanityInClarity", true);
            enableAmbushRepel = b.comment("Repel horror mod entities and freshly spawned ambush mobs away from protected players.").define("enableAmbushRepel", true);
            repelAllCloseHostiles = b.comment("When true, repel all hostile mobs within ambushRepelTriggerRange regardless of mod namespace.").define("repelAllCloseHostiles", false);
            ambushRepelTriggerRange = b.comment("Distance in blocks that triggers ambush repel.").defineInRange("ambushRepelTriggerRange", 4.5, 1.5, 12.0);
            ambushRepelTargetDistance = b.comment("Target distance in blocks when repelling ambush mobs.").defineInRange("ambushRepelTargetDistance", 9.0, 4.0, 20.0);
            horrorEntityNamespaces = b.comment("Mod namespaces whose non-friendly living entities are treated as horror ambush threats.")
                .defineListAllowEmpty(List.of("horrorEntityNamespaces"), () -> DEFAULT_HORROR_NAMESPACES, o -> o instanceof String s && !s.isBlank());
            jumpscareDummyEntityIds = b.comment("Exact entity registry IDs of pure jumpscare dummy entities to discard or cancel near protected players.")
                .defineListAllowEmpty(List.of("jumpscareDummyEntityIds"), () -> DEFAULT_JUMPSCARE_DUMMY_ENTITIES, o -> o instanceof String s && !s.isBlank());
            b.pop();

            b.push("interdiction");
            enableInterdictionField = b.comment("Master switch for the ProjectE-style switchable Interdiction repel field.").define("enableInterdictionField", true);
            repelWorksWithoutCarrier = b.comment("Allow Interdiction repel field even without Infinity Shield, Infinity Chestplate, or Origin Feast.").define("repelWorksWithoutCarrier", false);
            interdictionRadius = b.comment("Default repel field radius in blocks.").defineInRange("interdictionRadius", 7.0, 2.0, 24.0);
            interdictionBlockingRadius = b.comment("Expanded repel field radius while blocking with the Infinity Shield.").defineInRange("interdictionBlockingRadius", 10.0, 2.0, 32.0);
            interdictionForce = b.comment("Inverse-square repulsion strength coefficient.").defineInRange("interdictionForce", 1.35, 0.1, 5.0);
            interdictionMaxPushSpeed = b.comment("Maximum per-tick outward push speed applied to repelled mobs.").defineInRange("interdictionMaxPushSpeed", 0.85, 0.1, 3.0);
            reflectHostileProjectiles = b.comment("Reflect hostile projectiles back toward their attackers (false = discard instead).").define("reflectHostileProjectiles", true);
            shieldShockwaveRadius = b.comment("Radius of the shockwave triggered when blocking with the Infinity Shield.").defineInRange("shieldShockwaveRadius", 10.0, 2.0, 32.0);
            shieldShockwaveDamage = b.comment("Damage dealt to nearby hostile mobs by the Infinity Shield shockwave.").defineInRange("shieldShockwaveDamage", 2000.0, 0.0, 100000000.0);
            shieldShockwaveCooldownTicks = b.comment("Cooldown in ticks between Infinity Shield shockwaves.").defineInRange("shieldShockwaveCooldownTicks", 10, 0, 200);
            shieldBlockLeechRatio = b.comment("Fraction of max divinity shield restored on shockwave hit.").defineInRange("shieldBlockLeechRatio", 0.10, 0.0, 1.0);
            b.pop();

            b.push("capPierce");
            enableCapPierce = b.comment("Master switch for the toggleable damage-cap piercing and health-lock bypass system.").define("enableCapPierce", true);
            capPierceMode = b.comment("Piercing mode: CAP_BYPASS (uses setHealth to bypass hurt() damage caps) or DEEP_OVERRIDE (also writes LivingEntity.DATA_HEALTH_ID when setHealth is locked).")
                .define("capPierceMode", "CAP_BYPASS", o -> o instanceof String s && ("CAP_BYPASS".equalsIgnoreCase(s) || "DEEP_OVERRIDE".equalsIgnoreCase(s)));
            capPierceRatio = b.comment("Fraction of swallowed/capped damage pierced through to the target (note: compares against pre-armor attack amount minus HP & absorption lost).").defineInRange("capPierceRatio", 1.0, 0.0, 1.0);
            capPierceAllWeaponsWithOrigin = b.comment("Allow Origin Feast players to pierce damage caps with any weapon or gun (including TaCZ). When false, only Infinity Sword and Infinity Shield qualify.").define("capPierceAllWeaponsWithOrigin", true);
            capPierceMinShortfall = b.comment("Minimum shortfall between intended and dealt damage before triggering cap-pierce compensation.").defineInRange("capPierceMinShortfall", 1.0, 0.0, 1000.0);
            capPierceBossBlacklist = b.comment("Entity registry IDs exempted from cap-piercing (e.g. \"cataclysm:ignis\").")
                .defineListAllowEmpty(List.of("capPierceBossBlacklist"), () -> DEFAULT_CAP_PIERCE_BLACKLIST, o -> o instanceof String s && !s.isBlank());
            b.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue showHud;
        public final ForgeConfigSpec.BooleanValue hideHudWhenIdle;
        public final ForgeConfigSpec.IntValue hudOffsetX;
        public final ForgeConfigSpec.IntValue hudOffsetY;
        public final ForgeConfigSpec.BooleanValue playFeedbackSounds;
        public final ForgeConfigSpec.BooleanValue showReviveItemActivation;
        public final ForgeConfigSpec.BooleanValue compactHealthBar;
        public final ForgeConfigSpec.DoubleValue compactHealthThreshold;

        public final ForgeConfigSpec.BooleanValue enableSoundShield;
        public final ForgeConfigSpec.BooleanValue muteAllHorrorModAudio;
        public final ForgeConfigSpec.DoubleValue maxHostileSoundVolume;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockedSoundPatterns;
        public final ForgeConfigSpec.BooleanValue enableOverlayShield;
        public final ForgeConfigSpec.BooleanValue enableGenericAntiScareHeuristics;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockedScreenPatterns;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockedGuiOverlayPatterns;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockedRenderListenerPrefixes;
        public final ForgeConfigSpec.BooleanValue enableCameraStabilizer;
        public final ForgeConfigSpec.BooleanValue enablePostShaderShutdown;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> extraScareSoundIds;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockedPostShaders;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> allowedPostShaders;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockTitleFontNamespaces;

        Client(ForgeConfigSpec.Builder b) {
            b.push("hud");
            showHud = b.comment("Show compact divinity shield and revive status HUD.").define("showHud", true);
            hideHudWhenIdle = b.comment("Hide HUD when shield is full and revive is ready with no active flash.").define("hideHudWhenIdle", false);
            hudOffsetX = b.comment("Horizontal offset in pixels for the HUD panel.").defineInRange("hudOffsetX", 0, -1000, 1000);
            hudOffsetY = b.comment("Vertical offset in pixels for the HUD panel.").defineInRange("hudOffsetY", 0, -1000, 1000);
            playFeedbackSounds = b.comment("Play feedback sounds on shield hit, break, refill, and revive.").define("playFeedbackSounds", true);
            showReviveItemActivation = b.comment("Show totem-style dish activation animation on revive.").define("showReviveItemActivation", true);
            compactHealthBar = b.comment("Replace multi-row vanilla hearts with a modern single-row numeric health bar when max HP exceeds compactHealthThreshold.").define("compactHealthBar", true);
            compactHealthThreshold = b.comment("Max HP threshold above which the modern single-row numeric health bar replaces vanilla hearts (set 0.0 to always use it).").defineInRange("compactHealthThreshold", 20.0, 0.0, 1000.0);
            b.pop();

            b.push("antiScare");
            enableSoundShield = b.comment("Mute jumpscare sounds and clamp loud hostile/ambient sounds while Clarity shield is active.").define("enableSoundShield", true);
            muteAllHorrorModAudio = b.comment("Mute all audio (including horror music, chase themes, ambience, and Mokey/Dweller sounds) from recognized horror mod namespaces while Clarity shield is active.").define("muteAllHorrorModAudio", true);
            maxHostileSoundVolume = b.comment("Maximum allowed volume for hostile/ambient/master/neutral sounds while Clarity shield is active.").defineInRange("maxHostileSoundVolume", 0.85, 0.1, 2.0);
            blockedSoundPatterns = b.comment("Case-insensitive substrings matching sound IDs to mute completely.")
                .defineListAllowEmpty(List.of("blockedSoundPatterns"), () -> DEFAULT_BLOCKED_SOUND_PATTERNS, o -> o instanceof String s && !s.isBlank());
            enableOverlayShield = b.comment("Block jumpscare GUI overlays and gate MCreator RenderGuiEvent/ScreenEvent jumpscare listeners.").define("enableOverlayShield", true);
            enableGenericAntiScareHeuristics = b.comment("Enable built-in horror mod rules and universal heuristics (render listeners, screens, overlays, sounds, and camera shake) even when existing TOML lists are outdated.").define("enableGenericAntiScareHeuristics", true);
            blockedScreenPatterns = b.comment("Case-insensitive substrings matching Screen class names to block when opening.")
                .defineListAllowEmpty(List.of("blockedScreenPatterns"), () -> ScareRules.DEFAULT_BLOCKED_SCREEN_PATTERNS, o -> o instanceof String s && !s.isBlank());
            blockedGuiOverlayPatterns = b.comment("Case-insensitive substrings matching Forge IGuiOverlay IDs to cancel.")
                .defineListAllowEmpty(List.of("blockedGuiOverlayPatterns"), () -> DEFAULT_BLOCKED_GUI_OVERLAY_PATTERNS, o -> o instanceof String s && !s.isBlank());
            blockedRenderListenerPrefixes = b.comment("Class name prefixes of Forge RenderGuiEvent/ScreenEvent listeners to gate while Clarity shield is active.")
                .defineListAllowEmpty(List.of("blockedRenderListenerPrefixes"), () -> DEFAULT_BLOCKED_RENDER_LISTENER_PREFIXES, o -> o instanceof String s && !s.isBlank());
            enableCameraStabilizer = b.comment("Zero abnormal camera roll and clamp sudden FOV spikes while Clarity shield is active.").define("enableCameraStabilizer", true);
            enablePostShaderShutdown = b.comment("Shut down forced distortion/static post-processing shaders for non-spectators while Clarity shield is active.").define("enablePostShaderShutdown", true);
            extraScareSoundIds = b.comment("Additional exact sound IDs to mute, including Cave Horror screeches.")
                .defineListAllowEmpty(List.of("extraScareSoundIds"), () -> ScareRules.EXTRA_SOUNDS, o -> o instanceof String s && !s.isBlank());
            blockedPostShaders = b.comment("Block matching post effects only. A trailing colon selects a namespace, otherwise match a substring.")
                .defineListAllowEmpty(List.of("blockedPostShaders"), () -> ScareRules.SHADERS, o -> o instanceof String s && !s.isBlank());
            allowedPostShaders = b.comment("Allow before block. Same syntax as blockedPostShaders.")
                .defineListAllowEmpty(List.of("allowedPostShaders"), () -> List.of("man:shaders/post/transparency.json"), o -> o instanceof String s && !s.isBlank());
            blockTitleFontNamespaces = b.comment("Font namespaces treated as fullscreen jumpscare title overlays (e.g. From The Fog watching:watching_ui).")
                .defineListAllowEmpty(List.of("blockTitleFontNamespaces"), () -> DEFAULT_BLOCKED_TITLE_FONT_NAMESPACES, o -> o instanceof String s && !s.isBlank());
            b.pop();
        }
    }

    public static Rules.RuleParams toParams() {
        if (!COMMON_SPEC.isLoaded()) return Rules.RuleParams.DEFAULT;
        return new Rules.RuleParams(
            COMMON.lifeBonusBase.get().floatValue(),
            COMMON.lifeBonusDivine.get().floatValue(),
            COMMON.shieldMultBase.get().floatValue(),
            COMMON.shieldMultDivine.get().floatValue(),
            COMMON.shieldRegenDelayTicks.get().floatValue(),
            COMMON.shieldRegenRate.get().floatValue(),
            COMMON.perHitCapBase.get().floatValue(),
            COMMON.perHitCapDivine.get().floatValue(),
            COMMON.windowCapBase.get().floatValue(),
            COMMON.windowCapDivine.get().floatValue(),
            COMMON.divineHealRate.get().floatValue(),
            COMMON.reviveCooldownBase.get().longValue(),
            COMMON.reviveCooldownDivine.get().longValue(),
            COMMON.reviveGraceBase.get().longValue(),
            COMMON.reviveGraceDivine.get().longValue()
        );
    }

    public static boolean allowShiftReconsume() {
        return !COMMON_SPEC.isLoaded() || COMMON.allowShiftReconsume.get();
    }

    public static boolean preserveArmorOnFullShieldBlock() {
        return !COMMON_SPEC.isLoaded() || COMMON.preserveArmorOnFullShieldBlock.get();
    }

    public static boolean enableVoidRescue() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableVoidRescue.get();
    }

    public static int voidRescueSlowFallingTicks() {
        return COMMON_SPEC.isLoaded() ? COMMON.voidRescueSlowFallingTicks.get() : 100;
    }

    public static boolean enableCleanse() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableCleanse.get();
    }

    public static boolean isCleanseBlacklisted(String effectId) {
        if (effectId == null) return false;
        List<? extends String> list = COMMON_SPEC.isLoaded() ? COMMON.cleanseBlacklist.get() : DEFAULT_CLEANSE_BLACKLIST;
        return list.contains(effectId);
    }

    public static boolean enableReviveSlowness() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableReviveSlowness.get();
    }

    public static double reviveSlowRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.reviveSlowRadius.get() : 16.0;
    }

    public static int reviveSlowTicks() {
        return COMMON_SPEC.isLoaded() ? COMMON.reviveSlowTicks.get() : 100;
    }

    public static boolean enableInfinityGearUpgrade() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableInfinityGearUpgrade.get();
    }

    public static double swordSweepRadiusBase() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordSweepRadiusBase.get() : 6.0;
    }

    public static double swordSweepRadiusDivine() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordSweepRadiusDivine.get() : 10.0;
    }

    public static float swordSweepDamage() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordSweepDamage.get().floatValue() : 10000f;
    }

    public static float swordShieldLeechBase() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordShieldLeechBase.get().floatValue() : 0.05f;
    }

    public static float swordShieldLeechDivine() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordShieldLeechDivine.get().floatValue() : 0.10f;
    }

    public static int swordBeamCooldownTicks() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordBeamCooldownTicks.get() : 60;
    }

    public static double swordBeamRange() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordBeamRange.get() : 24.0;
    }

    public static double swordBeamRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordBeamRadius.get() : 6.0;
    }

    public static float swordBeamDamage() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordBeamDamage.get().floatValue() : 50000f;
    }

    public static boolean swordAoeMode() {
        return !COMMON_SPEC.isLoaded() || COMMON.swordAoeMode.get();
    }

    public static double swordAoeRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordAoeRadius.get() : 28.0;
    }

    public static double swordAoeDivineRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordAoeDivineRadius.get() : 40.0;
    }

    public static int swordAoeCooldownTicks() {
        return COMMON_SPEC.isLoaded() ? COMMON.swordAoeCooldownTicks.get() : 15;
    }

    public static float chestplateReflectDamage() {
        return COMMON_SPEC.isLoaded() ? COMMON.chestplateReflectDamage.get().floatValue() : 1000f;
    }

    public static double chestplateReflectRange() {
        return COMMON_SPEC.isLoaded() ? COMMON.chestplateReflectRange.get() : 8.0;
    }

    public static double chestplateProjectileClearRange() {
        return COMMON_SPEC.isLoaded() ? COMMON.chestplateProjectileClearRange.get() : 4.0;
    }

    public static double leggingsSpeedBonus() {
        return COMMON_SPEC.isLoaded() ? COMMON.leggingsSpeedBonus.get() : 0.25;
    }

    public static double bootsStepHeightBonus() {
        return COMMON_SPEC.isLoaded() ? COMMON.bootsStepHeightBonus.get() : 0.6;
    }

    public static boolean enableAntiScare() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableAntiScare.get();
    }

    public static boolean antiScareWorksWithoutDish() {
        return COMMON_SPEC.isLoaded() && COMMON.antiScareWorksWithoutDish.get();
    }

    public static boolean enableGenericAntiScareHeuristics() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableGenericAntiScareHeuristics.get();
    }

    public static boolean defuseFromTheFogCrash() {
        return !COMMON_SPEC.isLoaded() || COMMON.defuseFromTheFogCrash.get();
    }

    public static boolean clearVisionDebuffs() {
        return !COMMON_SPEC.isLoaded() || COMMON.clearVisionDebuffs.get();
    }

    public static boolean restoreSanityInClarity() {
        return !COMMON_SPEC.isLoaded() || COMMON.restoreSanityInClarity.get();
    }

    public static boolean enableAmbushRepel() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableAmbushRepel.get();
    }

    public static boolean repelAllCloseHostiles() {
        return COMMON_SPEC.isLoaded() && COMMON.repelAllCloseHostiles.get();
    }

    public static double ambushRepelTriggerRange() {
        return COMMON_SPEC.isLoaded() ? COMMON.ambushRepelTriggerRange.get() : 4.5;
    }

    public static double ambushRepelTargetDistance() {
        return COMMON_SPEC.isLoaded() ? COMMON.ambushRepelTargetDistance.get() : 9.0;
    }

    public static List<? extends String> horrorEntityNamespaces() {
        return COMMON_SPEC.isLoaded() ? COMMON.horrorEntityNamespaces.get() : DEFAULT_HORROR_NAMESPACES;
    }

    public static List<? extends String> jumpscareDummyEntityIds() {
        return COMMON_SPEC.isLoaded() ? COMMON.jumpscareDummyEntityIds.get() : DEFAULT_JUMPSCARE_DUMMY_ENTITIES;
    }

    public static boolean enableInterdictionField() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableInterdictionField.get();
    }

    public static boolean repelWorksWithoutCarrier() {
        return COMMON_SPEC.isLoaded() && COMMON.repelWorksWithoutCarrier.get();
    }

    public static double interdictionRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.interdictionRadius.get() : 7.0;
    }

    public static double interdictionBlockingRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.interdictionBlockingRadius.get() : 10.0;
    }

    public static double interdictionForce() {
        return COMMON_SPEC.isLoaded() ? COMMON.interdictionForce.get() : 1.35;
    }

    public static double interdictionMaxPushSpeed() {
        return COMMON_SPEC.isLoaded() ? COMMON.interdictionMaxPushSpeed.get() : 0.85;
    }

    public static boolean reflectHostileProjectiles() {
        return !COMMON_SPEC.isLoaded() || COMMON.reflectHostileProjectiles.get();
    }

    public static double shieldShockwaveRadius() {
        return COMMON_SPEC.isLoaded() ? COMMON.shieldShockwaveRadius.get() : 10.0;
    }

    public static float shieldShockwaveDamage() {
        return COMMON_SPEC.isLoaded() ? COMMON.shieldShockwaveDamage.get().floatValue() : 2000f;
    }

    public static int shieldShockwaveCooldownTicks() {
        return COMMON_SPEC.isLoaded() ? COMMON.shieldShockwaveCooldownTicks.get() : 10;
    }

    public static float shieldBlockLeechRatio() {
        return COMMON_SPEC.isLoaded() ? COMMON.shieldBlockLeechRatio.get().floatValue() : 0.10f;
    }

    public static boolean enableCapPierce() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableCapPierce.get();
    }

    public static String normalizeCapPierceMode(String mode) {
        if (mode == null) return null;
        if ("CAP_BYPASS".equalsIgnoreCase(mode)) return "CAP_BYPASS";
        if ("DEEP_OVERRIDE".equalsIgnoreCase(mode)) return "DEEP_OVERRIDE";
        return null;
    }

    public static String capPierceMode() {
        if (!COMMON_SPEC.isLoaded()) {
            return runtimePierceMode;
        }
        String normalized = normalizeCapPierceMode(COMMON.capPierceMode.get());
        return normalized != null ? normalized : "CAP_BYPASS";
    }

    public static boolean setCapPierceMode(String mode) {
        return setCapPierceMode(mode, true);
    }

    static synchronized boolean setCapPierceMode(String mode, boolean persistToDisk) {
        String normalized = normalizeCapPierceMode(mode);
        if (normalized == null) return false;
        String prev = capPierceMode();
        runtimePierceMode = normalized;
        if (COMMON_SPEC.isLoaded()) {
            if (!normalized.equals(prev)) {
                COMMON.capPierceMode.set(normalized);
                if (persistToDisk) {
                    try {
                        COMMON_SPEC.save();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        return true;
    }

    public static float capPierceRatio() {
        return COMMON_SPEC.isLoaded() ? COMMON.capPierceRatio.get().floatValue() : 1.0f;
    }

    public static boolean capPierceAllWeaponsWithOrigin() {
        return !COMMON_SPEC.isLoaded() || COMMON.capPierceAllWeaponsWithOrigin.get();
    }

    public static float capPierceMinShortfall() {
        return COMMON_SPEC.isLoaded() ? COMMON.capPierceMinShortfall.get().floatValue() : 1.0f;
    }

    public static boolean isCapPierceBlacklisted(String entityId) {
        if (entityId == null) return false;
        List<? extends String> list = COMMON_SPEC.isLoaded() ? COMMON.capPierceBossBlacklist.get() : DEFAULT_CAP_PIERCE_BLACKLIST;
        for (String entry : list) {
            if (entry != null && entry.equalsIgnoreCase(entityId)) {
                return true;
            }
        }
        return false;
    }

    public static boolean enableStackableHp() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableStackableHp.get();
    }

    public static float worldFruitStackHp() {
        return COMMON_SPEC.isLoaded() ? COMMON.worldFruitStackHp.get().floatValue() : 40.0f;
    }

    public static float originFeastStackHp() {
        return COMMON_SPEC.isLoaded() ? COMMON.originFeastStackHp.get().floatValue() : 180.0f;
    }

    public static float maxStackedHpBonus() {
        return COMMON_SPEC.isLoaded() ? COMMON.maxStackedHpBonus.get().floatValue() : 100000.0f;
    }

    public static boolean enableVanillaAbsorption() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableVanillaAbsorption.get();
    }

    public static int absorptionDurationTicks() {
        return COMMON_SPEC.isLoaded() ? COMMON.absorptionDurationTicks.get() : 2400;
    }

    public static int absorptionAmplifierBase() {
        return COMMON_SPEC.isLoaded() ? COMMON.absorptionAmplifierBase.get() : 3;
    }

    public static int absorptionAmplifierDivine() {
        return COMMON_SPEC.isLoaded() ? COMMON.absorptionAmplifierDivine.get() : 4;
    }

    public static boolean divineAutoRefreshAbsorption() {
        return !COMMON_SPEC.isLoaded() || COMMON.divineAutoRefreshAbsorption.get();
    }

    public static boolean enableDivineFlight() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableDivineFlight.get();
    }

    public static boolean enableDivineNightVision() {
        return !COMMON_SPEC.isLoaded() || COMMON.enableDivineNightVision.get();
    }

    public static int divineSpeedAmplifier() {
        return COMMON_SPEC.isLoaded() ? COMMON.divineSpeedAmplifier.get() : 1;
    }

    public static int divineJumpAmplifier() {
        return COMMON_SPEC.isLoaded() ? COMMON.divineJumpAmplifier.get() : 1;
    }

    public static boolean divineNoFallDamage() {
        return !COMMON_SPEC.isLoaded() || COMMON.divineNoFallDamage.get();
    }

    public static double divineStepHeightBonus() {
        return COMMON_SPEC.isLoaded() ? COMMON.divineStepHeightBonus.get() : 0.6;
    }

    public static boolean showHud() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.showHud.get();
    }

    public static boolean hideHudWhenIdle() {
        return CLIENT_SPEC.isLoaded() && CLIENT.hideHudWhenIdle.get();
    }

    public static int hudOffsetX() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.hudOffsetX.get() : 0;
    }

    public static int hudOffsetY() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.hudOffsetY.get() : 0;
    }

    public static boolean playFeedbackSounds() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.playFeedbackSounds.get();
    }

    public static boolean showReviveItemActivation() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.showReviveItemActivation.get();
    }

    public static boolean compactHealthBar() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.compactHealthBar.get();
    }

    public static float compactHealthThreshold() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.compactHealthThreshold.get().floatValue() : 20.0f;
    }

    public static boolean enableSoundShield() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.enableSoundShield.get();
    }

    public static float maxHostileSoundVolume() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.maxHostileSoundVolume.get().floatValue() : 0.85f;
    }

    public static List<? extends String> blockedSoundPatterns() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.blockedSoundPatterns.get() : DEFAULT_BLOCKED_SOUND_PATTERNS;
    }

    public static boolean enableOverlayShield() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.enableOverlayShield.get();
    }

    public static List<? extends String> blockedGuiOverlayPatterns() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.blockedGuiOverlayPatterns.get() : DEFAULT_BLOCKED_GUI_OVERLAY_PATTERNS;
    }

    public static List<? extends String> blockedRenderListenerPrefixes() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.blockedRenderListenerPrefixes.get() : DEFAULT_BLOCKED_RENDER_LISTENER_PREFIXES;
    }

    public static boolean enableCameraStabilizer() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.enableCameraStabilizer.get();
    }

    public static boolean enablePostShaderShutdown() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.enablePostShaderShutdown.get();
    }

    public static List<? extends String> extraScareSoundIds() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.extraScareSoundIds.get() : ScareRules.EXTRA_SOUNDS;
    }

    public static List<? extends String> blockedPostShaders() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.blockedPostShaders.get() : ScareRules.SHADERS;
    }

    public static List<? extends String> allowedPostShaders() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.allowedPostShaders.get() : List.of("man:shaders/post/transparency.json");
    }

    public static List<? extends String> blockTitleFontNamespaces() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.blockTitleFontNamespaces.get() : DEFAULT_BLOCKED_TITLE_FONT_NAMESPACES;
    }

    public static boolean enableClientGenericAntiScareHeuristics() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.enableGenericAntiScareHeuristics.get();
    }

    public static List<? extends String> blockedScreenPatterns() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.blockedScreenPatterns.get() : ScareRules.DEFAULT_BLOCKED_SCREEN_PATTERNS;
    }

    public static boolean muteAllHorrorModAudio() {
        return !CLIENT_SPEC.isLoaded() || CLIENT.muteAllHorrorModAudio.get();
    }
}
