package com.hbm.port.config;

import com.hbm.port.material.tool.ability.ToolAbilityConfig;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 1.20.1 Forge port of the 1.7.10 {@code com.hbm.config} classes that ported code paths actually
 * consult: {@code GeneralConfig} (general / 528 / LBSM), {@code MachineConfig},
 * {@code MobConfig} (glyphid half), {@code RadiationConfig} (radiation / hazard / pollution),
 * {@code BombConfig} (nukes / explosions), {@code ToolConfig} and the CIWS entry of
 * {@code WeaponConfig}. Option names, categories, defaults and comments are the original
 * {@code loadFromConfig} ones; where a Java field initializer in 1.7.10 disagrees with the
 * {@code createConfig...} default, the config default wins, exactly as it did at runtime.
 *
 * <p>Registered as a SERVER config ({@code hbm.toml}) by {@link ConfigRegistration}, following
 * the port's existing slice configs ({@code hbm-crates.toml}, {@code hbm-plants.toml},
 * {@code hbm-rad2.toml}). Slice-local configs that already exist (crates, virus, plants
 * mycelium) are not duplicated here except for {@code enableMyceliumSpread}, which the central
 * config now also carries; {@code BlockMush} accepts either source (see the slice NOTES).
 *
 * <p>Accessors replicate the load-time forcing of the originals: 528 sub-flags read false while
 * 528 is off, LBSM reads false while 528 is on, rampant sub-flags read true while rampant mode
 * is on (with the scout threshold / swarm chance / pollution multiplier adjustments), and the
 * {@code VersatileConfig} RTG and decay-chance formulas. Every accessor falls back to the
 * original default when the config is not loaded yet, so values captured during registration
 * keep the pre-config defaults the constants they replace had.
 */
public final class HbmConfig {
    public static final ForgeConfigSpec SPEC;

    // 01_general (GeneralConfig)
    public static final ForgeConfigSpec.BooleanValue ENABLE_MYCELIUM_SPREAD;
    public static final ForgeConfigSpec.BooleanValue ENABLE_EXPENSIVE_MODE;

    // 528 (GeneralConfig)
    public static final ForgeConfigSpec.BooleanValue ENABLE_528;
    public static final ForgeConfigSpec.BooleanValue X528_FORCE_REASIM_BOILERS;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_COLTAN_DEPOSIT;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_COLTAN_SPAWNING;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_BOSNIA_SIMULATOR;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_NETHER_BURN;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_PRESSURIZED_RECIPES;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_EXPLOSIVE_ENERGISTICS;
    public static final ForgeConfigSpec.BooleanValue X528_ENABLE_MACHINE_GRAVITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> X528_ORE_COLTAN_FREQUENCY;

    // LESS BULLSHIT MODE (GeneralConfig)
    public static final ForgeConfigSpec.BooleanValue ENABLE_LBSM;
    public static final ForgeConfigSpec.BooleanValue LBSM_SHORT_DECAY;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_ARMOR;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_TOOL;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_ALLOY;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_CHEMISTRY;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_CENTRIFUGE;
    public static final ForgeConfigSpec.BooleanValue LBSM_UNLOCK_ANVIL;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_CRAFTING;
    public static final ForgeConfigSpec.BooleanValue LBSM_SIMPLE_MEDICINE;
    public static final ForgeConfigSpec.BooleanValue LBSM_SAFE_CRATES;
    public static final ForgeConfigSpec.BooleanValue LBSM_SAFE_ME_DRIVES;
    public static final ForgeConfigSpec.ConfigValue<Integer> LBSM_SCHRAB_ORE_RATE;

    // 09_machines (MachineConfig)
    public static final ForgeConfigSpec.BooleanValue SCALE_RTG_POWER;
    public static final ForgeConfigSpec.BooleanValue DO_RTGS_DECAY;

    // 04_dungeons (WorldConfig, jungle dungeon entry)
    public static final ForgeConfigSpec.ConfigValue<Integer> JUNGLE_DUNGEON_SPAWN;

    // 12_mobs (MobConfig, glyphid half)
    public static final ForgeConfigSpec.BooleanValue ENABLE_HIVES;
    public static final ForgeConfigSpec.ConfigValue<Integer> HIVE_SPAWN;
    public static final ForgeConfigSpec.ConfigValue<Double> SCOUT_THRESHOLD;
    public static final ForgeConfigSpec.ConfigValue<Double> SPAWN_MAX;
    public static final ForgeConfigSpec.ConfigValue<Double> TARGETING_THRESHOLD;
    public static final ForgeConfigSpec.ConfigValue<Integer> SCOUT_SWARM_SPAWN;
    public static final ForgeConfigSpec.ConfigValue<Integer> LARGE_HIVE_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Integer> LARGE_HIVE_THRESHOLD;
    public static final ForgeConfigSpec.BooleanValue WAYPOINT_DEBUG;
    public static final ForgeConfigSpec.ConfigValue<Integer> BASE_SWARM_SIZE;
    public static final ForgeConfigSpec.ConfigValue<Double> SWARM_SCALING_MULT;
    public static final ForgeConfigSpec.ConfigValue<Integer> SOOT_STEP;
    public static final ForgeConfigSpec.ConfigValue<Integer> SWARM_COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> GLYPHID_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> BRAWLER_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> BOMBARDIER_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> BLASTER_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> DIGGER_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> BEHEMOTH_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> BRENDA_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> JOHNSON_CHANCE;
    public static final ForgeConfigSpec.BooleanValue RAMPANT_MODE;
    public static final ForgeConfigSpec.BooleanValue RAMPANT_SCOUT_SPAWN;
    public static final ForgeConfigSpec.ConfigValue<Double> RAMPANT_SCOUT_SPAWN_THRESH;
    public static final ForgeConfigSpec.ConfigValue<Integer> RAMPANT_SCOUT_SPAWN_CHANCE;
    public static final ForgeConfigSpec.BooleanValue RAMPANT_EXTENDED_TARGETING;
    public static final ForgeConfigSpec.BooleanValue RAMPANT_DIG;
    public static final ForgeConfigSpec.BooleanValue RAMPANT_GLYPHID_GUIDANCE;
    public static final ForgeConfigSpec.ConfigValue<Double> RAMPANT_SMOKE_STACK_OVERRIDE;
    public static final ForgeConfigSpec.BooleanValue SCOUT_INITIAL_SPAWN;
    public static final ForgeConfigSpec.ConfigValue<Double> POLLUTION_MULT;

    // 13_radiation / 14_hazard / 16_pollution (RadiationConfig)
    public static final ForgeConfigSpec.ConfigValue<Integer> FOG_RAD;
    public static final ForgeConfigSpec.ConfigValue<Integer> FOG_CH;
    public static final ForgeConfigSpec.ConfigValue<Double> HELL_RAD;
    public static final ForgeConfigSpec.BooleanValue WORLD_RAD_EFFECTS;
    public static final ForgeConfigSpec.ConfigValue<Integer> WORLD_RAD;
    public static final ForgeConfigSpec.ConfigValue<Integer> WORLD_RAD_THRESHOLD;
    public static final ForgeConfigSpec.BooleanValue CLEANUP_DEAD_DIRT;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CONTAMINATION;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CHUNK_RADS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_PRISM;
    public static final ForgeConfigSpec.BooleanValue DISABLE_ASBESTOS;
    public static final ForgeConfigSpec.BooleanValue DISABLE_COALDUST;
    public static final ForgeConfigSpec.BooleanValue DISABLE_HOT;
    public static final ForgeConfigSpec.BooleanValue DISABLE_EXPLOSIVE;
    public static final ForgeConfigSpec.BooleanValue DISABLE_HYDROACTIVE;
    public static final ForgeConfigSpec.BooleanValue DISABLE_BLINDING;
    public static final ForgeConfigSpec.BooleanValue DISABLE_FIBROSIS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_POLLUTION;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LEAD_FROM_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LEAD_POISONING;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SOOT_FOG;
    public static final ForgeConfigSpec.BooleanValue ENABLE_POISON;
    public static final ForgeConfigSpec.ConfigValue<Double> BUFF_MOB_THRESHOLD;
    public static final ForgeConfigSpec.ConfigValue<Double> SOOT_FOG_THRESHOLD;
    public static final ForgeConfigSpec.ConfigValue<Double> SOOT_FOG_DIVISOR;
    public static final ForgeConfigSpec.ConfigValue<Double> SMOKE_STACK_SOOT_MULT;

    // 03_nukes / 06_explosions (BombConfig)
    public static final ForgeConfigSpec.ConfigValue<Integer> GADGET_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> BOY_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> MAN_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> MIKE_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> TSAR_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> PROTOTYPE_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> FLEIJA_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> MISSILE_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> MIRV_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> FATMAN_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> NUKA_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> ASCHRAB_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> SOLINIUM_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> N2_RADIUS;
    public static final ForgeConfigSpec.ConfigValue<Integer> LIMIT_EXPLOSION_LIFESPAN;
    public static final ForgeConfigSpec.ConfigValue<Integer> BLAST_SPEED;
    public static final ForgeConfigSpec.ConfigValue<Integer> MK5_BLAST_TIME;
    public static final ForgeConfigSpec.ConfigValue<Integer> FALLOUT_RANGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> FALLOUT_DELAY;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CHUNK_LOADING;
    public static final ForgeConfigSpec.ConfigValue<Integer> EXPLOSION_ALGORITHM;

    // 11_tools (ToolConfig)
    public static final ForgeConfigSpec.ConfigValue<Integer> RECURSION_DEPTH;
    public static final ForgeConfigSpec.BooleanValue RECURSION_STONE;
    public static final ForgeConfigSpec.BooleanValue RECURSION_NETHERRACK;
    public static final ForgeConfigSpec.BooleanValue ABILITY_HAMMER;
    public static final ForgeConfigSpec.BooleanValue ABILITY_VEIN;
    public static final ForgeConfigSpec.BooleanValue ABILITY_LUCK;
    public static final ForgeConfigSpec.BooleanValue ABILITY_SILK;
    public static final ForgeConfigSpec.BooleanValue ABILITY_FURNACE;
    public static final ForgeConfigSpec.BooleanValue ABILITY_SHREDDER;
    public static final ForgeConfigSpec.BooleanValue ABILITY_CENTRIFUGE;
    public static final ForgeConfigSpec.BooleanValue ABILITY_CRYSTALLIZER;
    public static final ForgeConfigSpec.BooleanValue ABILITY_MERCURY;
    public static final ForgeConfigSpec.BooleanValue ABILITY_EXPLOSION;

    // 07_redstone_over_radio (ServerConfig)
    public static final ForgeConfigSpec.BooleanValue ROR_ALLOW_PING;

    // 07_missile_machines (WeaponConfig)
    public static final ForgeConfigSpec.ConfigValue<Integer> CIWS_ACCURACY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("01_general");
        b.comment("Allows glowing mycelium to spread").translation("config.hbm.enable_mycelium_spread");
        ENABLE_MYCELIUM_SPREAD = b.define("1.01_enableMyceliumSpread", false);
        b.comment("It does what the name implies.").translation("config.hbm.enable_expensive_mode");
        ENABLE_EXPENSIVE_MODE = b.define("1.99_enableExpensiveMode", false);
        b.pop();

        b.push("528");
        b.comment("The central toggle for 528 mode, required TRUE for most subsequent toggles to work.")
                .translation("config.hbm.enable528_mode");
        ENABLE_528 = b.define("enable528Mode", false);
        X528_FORCE_REASIM_BOILERS = bool(b, "X528_forceReasimBoilers", true,
                "Keeps the RBMK dial for ReaSim boilers on, preventing use of non-ReaSim boiler columns and forcing the use of steam in-/outlets");
        X528_ENABLE_COLTAN_DEPOSIT = bool(b, "X528_enableColtanDeposit", true,
                "Enables the coltan deposit. A large amount of coltan will spawn around a single random location in the world.");
        X528_ENABLE_COLTAN_SPAWNING = bool(b, "X528_enableColtanSpawning", false,
                "Enables coltan ore as a random spawn in the world. Unlike the deposit option, coltan will not just spawn in one central location.");
        X528_ENABLE_BOSNIA_SIMULATOR = bool(b, "X528_enableBosniaSimulator", true,
                "Enables anti tank mines spawning all over the world.");
        X528_ENABLE_NETHER_BURN = bool(b, "X528_enable528NetherBurn", true, "Whether players burn in the nether");
        X528_ENABLE_PRESSURIZED_RECIPES = bool(b, "X528_enable528PressurizedRecipes", true,
                "Sets some recipes to require pressurized input fluid");
        X528_ENABLE_EXPLOSIVE_ENERGISTICS = bool(b, "X528_enable528ExplosiveEnergistics", true,
                "Renders AE2 unusable.");
        X528_ENABLE_MACHINE_GRAVITY = bool(b, "X528_enable528MachineGravity", true,
                "Requires most large machines to have a proper foundation, or else they tilt and break.");
        X528_ORE_COLTAN_FREQUENCY = intVal(b, "X528_oreColtanFrequency", 2,
                "Determines how many coltan ore veins are to be expected in a chunk. These values do not affect the frequency in deposits, and only apply if random coltan spanwing is enabled.");
        b.pop();

        b.push("LESS BULLSHIT MODE");
        ENABLE_LBSM = bool(b, "enableLessBullshitMode", false,
                "The central toggle for LBS mode. Forced OFF when 528 is enabled!");
        LBSM_SHORT_DECAY = bool(b, "LBSM_shortDecay", true,
                "When enabled, this will highly accelerate the speed at which nuclear waste disposal drums decay their contents. 60x faster than 528 mode and 5-12x faster than on normal mode.");
        LBSM_SIMPLE_ARMOR = bool(b, "LBSM_recipeSimpleArmor", true,
                "When enabled, simplifies the recipe for armor sets like starmetal or schrabidium.");
        LBSM_SIMPLE_TOOL = bool(b, "LBSM_recipeSimpleTool", true,
                "When enabled, simplifies the recipe for tool sets like starmetal or scrhabidium");
        LBSM_SIMPLE_ALLOY = bool(b, "LBSM_recipeSimpleAlloy", true,
                "When enabled, adds some blast furnace recipes to make certain things cheaper");
        LBSM_SIMPLE_CHEMISTRY = bool(b, "LBSM_recipeSimpleChemistry", true,
                "When enabled, simplifies some chemical plant recipes");
        LBSM_SIMPLE_CENTRIFUGE = bool(b, "LBSM_recipeSimpleCentrifuge", true,
                "When enabled, enhances centrifuge outputs to make rare materials more common");
        LBSM_UNLOCK_ANVIL = bool(b, "LBSM_recipeUnlockAnvil", true,
                "When enabled, all anvil recipes are available at tier 1");
        LBSM_SIMPLE_CRAFTING = bool(b, "LBSM_recipeSimpleCrafting", true,
                "When enabled, some uncraftable or more expansive items get simple crafting recipes. Scorched uranium also becomes washable");
        LBSM_SIMPLE_MEDICINE = bool(b, "LBSM_recipeSimpleMedicine", true,
                "When enabled, makes some medicine recipes (like ones that require bismuth) much more affordable");
        LBSM_SAFE_CRATES = bool(b, "LBSM_safeCrates", true,
                "When enabled, prevents crates from becoming radioactive");
        LBSM_SAFE_ME_DRIVES = bool(b, "LBSM_safeMEDrives", true,
                "When enabled, prevents ME Drives and Portable Cells from becoming radioactive");
        LBSM_SCHRAB_ORE_RATE = intVal(b, "LBSM_schrabOreRate", 20,
                "Changes the amount of uranium ore needed on average to create one schrabidium ore using nukes. Standard mode value is 100");
        b.pop();

        b.push("09_machines");
        b.comment("Should RTG/Betavoltaic fuel power scale down as it decays?").translation("config.hbm.scale_rtg_power");
        SCALE_RTG_POWER = b.define("9.00_scaleRTGPower", false);
        b.comment("Should RTG/Betavoltaic fuel decay at all?").translation("config.hbm.do_rtgs_decay");
        DO_RTGS_DECAY = b.define("9.01_doRTGsDecay", true);
        b.pop();

        b.push("04_dungeons");
        b.comment("Spawn jungle dungeon on every nTH chunk")
                .translation("config.hbm.jungle_dungeon_spawn");
        JUNGLE_DUNGEON_SPAWN = b.define("4.23_jungleDungeonSpawn", 2000);
        b.pop();

        b.push("12_mobs");
        b.comment("Whether glyphid hives should spawn").translation("config.hbm.enable_hives");
        ENABLE_HIVES = b.define("12.G00_enableHives", true);
        b.translation("config.hbm.hive_spawn");
        HIVE_SPAWN = intVal(b, "12.G01_hiveSpawn", 256, "The average amount of chunks per hive");
        SCOUT_THRESHOLD = dbl(b, "12.G02_scoutThreshold", 1D, "Minimum amount of soot for scouts to spawn");
        SPAWN_MAX = dbl(b, "12.G07_spawnMax", 50D,
                "Maximum amount of glyphids being able to exist at once through natural spawning");
        TARGETING_THRESHOLD = dbl(b, "12.G08_targetingThreshold", 1D,
                "Minimum amount of soot required for glyphids' extended targeting range to activate");
        SCOUT_SWARM_SPAWN = intVal(b, "12.G10_scoutSwarmSpawn", 3,
                "How likely are scouts to spawn in swarms, 1 in x chance format");
        LARGE_HIVE_CHANCE = intVal(b, "12.G11_largeHiveChance", 5,
                "The chance for a large hive to spawn, formula: 1/x");
        LARGE_HIVE_THRESHOLD = intVal(b, "12.G12_largeHiveThreshold", 20,
                "The soot threshold for a large hive to spawn");
        WAYPOINT_DEBUG = bool(b, "12.G13_waypointDebug", false,
                "Allows glyphid waypoints to be seen, mainly used for debugging, also useful as an aid against them");
        BASE_SWARM_SIZE = intVal(b, "12.GS01_baseSwarmSize", 5, "The basic, soot-less swarm size");
        SWARM_SCALING_MULT = dbl(b, "12.GS02_swarmScalingMult", 1.2D,
                "By how much should swarm size scale by per soot amount determined below");
        SOOT_STEP = intVal(b, "12.GS03_sootStep", 50,
                "The soot amount the above multiplier applies to the swarm size");
        SWARM_COOLDOWN_SECONDS = intVal(b, "12.GS04_swarmCooldown", 120,
                "How often do glyphid swarms spawn, in seconds");
        GLYPHID_CHANCE = chance(b, "12.GC01_glyphidChance", List.of(50, -45, 0),
                "Base Spawn chance and soot modifier for a glyphid grunt");
        BRAWLER_CHANCE = chance(b, "12.GC02_brawlerChance", List.of(10, 30, 1),
                "Base Spawn chance and soot modifier for a glyphid brawler");
        BOMBARDIER_CHANCE = chance(b, "12.GC03_bombardierChance", List.of(20, -15, 1),
                "Base Spawn chance and soot modifier for a glyphid bombardier");
        BLASTER_CHANCE = chance(b, "12.GC04_blasterChance", List.of(-5, 40, 5),
                "Base Spawn chance and soot modifier for a glyphid blaster");
        DIGGER_CHANCE = chance(b, "12.GC05_diggerChance", List.of(-15, 25, 5),
                "Base Spawn chance and soot modifier for a glyphid digger");
        BEHEMOTH_CHANCE = chance(b, "12.GC06_behemothChance", List.of(-30, 45, 10),
                "Base Spawn chance and soot modifier for a glyphid behemoth");
        BRENDA_CHANCE = chance(b, "12.GC07_brendaChance", List.of(-50, 60, 20),
                "Base Spawn chance and soot modifier for a glyphid brenda");
        JOHNSON_CHANCE = chance(b, "12.GC08_johnsonChance", List.of(-50, 60, 50),
                "Base Spawn chance and soot modifier for Big Man Johnson");
        b.comment("The main rampant mode toggle, enables all other features associated with it")
                .translation("config.hbm.rampant_mode");
        RAMPANT_MODE = b.define("12.R01_rampantMode", false);
        RAMPANT_SCOUT_SPAWN = bool(b, "12.R02_rampantScoutSpawn", false,
                "Whether scouts should spawn natually in highly polluted chunks");
        RAMPANT_SCOUT_SPAWN_THRESH = dbl(b, "12.R02.1_rampantScoutSpawnThresh", 13D,
                "How much soot is needed for scouts to naturally spawn");
        RAMPANT_SCOUT_SPAWN_CHANCE = intVal(b, "12.R02.2_rampantScoutSpawnChance", 1400,
                "How often scouts naturally spawn per mob population, 1/x format, the bigger the number, the more uncommon the scouts");
        RAMPANT_EXTENDED_TARGETING = bool(b, "12.R03_rampantExtendedTargeting", false,
                "Whether Glyphids should have the extended targetting always enabled");
        RAMPANT_DIG = bool(b, "12.R04_rampantDig", false,
                "Whether Glyphids should be able to dig to waypoints");
        RAMPANT_GLYPHID_GUIDANCE = bool(b, "12.R05_rampantGlyphidGuidance", false,
                "Whether Glyphids should always expand toward a player's spawnpoint");
        RAMPANT_SMOKE_STACK_OVERRIDE = dbl(b, "12.R06_rampantSmokeStackOverride", 0.4D,
                "How much should the smokestack multiply soot by when on rampant mode");
        SCOUT_INITIAL_SPAWN = bool(b, "12.R07_scoutInitialSpawn", false,
                "Whether glyphid scouts should be able to spawn on the first swarm of a hive, causes glyphids to expand significantly faster");
        b.comment("A multiplier for soot emitted, whether you want to increase or decrease it")
                .translation("config.hbm.pollution_mult");
        POLLUTION_MULT = b.define("12.R08_pollutionMult", 1D);
        b.pop();

        b.push("13_radiation");
        FOG_RAD = intVal(b, "FOG_00_threshold", 100, "Radiation in RADs required for fog to spawn");
        FOG_CH = intVal(b, "FOG_01_threshold", 20, "1:n chance of fog spawning every second");
        HELL_RAD = dbl(b, "AMBIENT_00_nether", 0.1D, "RAD/s in the nether");
        WORLD_RAD_EFFECTS = bool(b, "RADWORLD_00_toggle", true,
                "Whether high radiation levels should perform changes in the world");
        WORLD_RAD = intVal(b, "RADWORLD_01_amount", 10,
                "How many block operations radiation can perform per tick");
        WORLD_RAD_THRESHOLD = intVal(b, "RADWORLD_02_minimum", 20,
                "The least amount of RADs required for block modification to happen");
        CLEANUP_DEAD_DIRT = bool(b, "RADWORLD_03_regrow", false,
                "Whether dead grass and mycelium should decay into dirt");
        ENABLE_CONTAMINATION = bool(b, "RADIATION_00_enableContamination", true,
                "Toggles player contamination (and negative effects from radiation poisoning)");
        ENABLE_CHUNK_RADS = bool(b, "RADIATION_01_enableChunkRads", true,
                "Toggles the world radiation system (chunk radiation only, some blocks use an AoE!)");
        ENABLE_PRISM = bool(b, "RADIATION_99_enablePRISM", false,
                "Enables the new 3D resistance-aware PRISM radiation system");
        b.pop();

        b.push("14_hazard");
        DISABLE_ASBESTOS = bool(b, "HAZ_00_disableAsbestos", false,
                "When turned off, all asbestos hazards are disabled");
        DISABLE_COALDUST = bool(b, "HAZ_01_disableCoaldust", false,
                "When turned off, all coal dust hazards are disabled");
        DISABLE_HOT = bool(b, "HAZ_02_disableHot", false, "When turned off, all hot hazards are disabled");
        DISABLE_EXPLOSIVE = bool(b, "HAZ_03_disableExplosive", false,
                "When turned off, all explosive hazards are disabled");
        DISABLE_HYDROACTIVE = bool(b, "HAZ_04_disableHydroactive", false,
                "When turned off, all hydroactive hazards are disabled");
        DISABLE_BLINDING = bool(b, "HAZ_05_disableBlinding", false,
                "When turned off, all blinding hazards are disabled");
        DISABLE_FIBROSIS = bool(b, "HAZ_06_disableFibrosis", false,
                "When turned off, all fibrosis hazards are disabled");
        b.pop();

        b.push("16_pollution");
        ENABLE_POLLUTION = bool(b, "POL_00_enablePollution", true,
                "If disabled, none of the polltuion related things will work");
        ENABLE_LEAD_FROM_BLOCKS = bool(b, "POL_01_enableLeadFromBlocks", true,
                "Whether breaking blocks in heavy metal polluted areas will poison the player");
        ENABLE_LEAD_POISONING = bool(b, "POL_02_enableLeadPoisoning", true,
                "Whether being in a heavy metal polluted area will poison the player");
        ENABLE_SOOT_FOG = bool(b, "POL_03_enableSootFog", true, "Whether smog should be visible");
        ENABLE_POISON = bool(b, "POL_04_enablePoison", true,
                "Whether being in a poisoned area will affect the player");
        BUFF_MOB_THRESHOLD = dbl(b, "POL_05_buffMobThreshold", 15D,
                "The amount of soot required to buff naturally spawning mobs");
        SOOT_FOG_THRESHOLD = dbl(b, "POL_06_sootFogThreshold", 35D,
                "How much soot is required for smog to become visible");
        SOOT_FOG_DIVISOR = dbl(b, "POL_07_sootFogDivisor", 120D,
                "The divisor for smog, higher numbers will require more soot for the same smog density");
        SMOKE_STACK_SOOT_MULT = dbl(b, "POL_08_smokeStackSootMult", 0.8D,
                "How much does smokestack multiply soot by, with decimal values reducing the soot");
        b.pop();

        b.push("03_nukes");
        GADGET_RADIUS = intVal(b, "3.00_gadgetRadius", 150, "Radius of the Gadget");
        BOY_RADIUS = intVal(b, "3.01_boyRadius", 120, "Radius of Little Boy");
        MAN_RADIUS = intVal(b, "3.02_manRadius", 175, "Radius of Fat Man");
        MIKE_RADIUS = intVal(b, "3.03_mikeRadius", 250, "Radius of Ivy Mike");
        TSAR_RADIUS = intVal(b, "3.04_tsarRadius", 500, "Radius of the Tsar Bomba");
        PROTOTYPE_RADIUS = intVal(b, "3.05_prototypeRadius", 150, "Radius of the Prototype");
        FLEIJA_RADIUS = intVal(b, "3.06_fleijaRadius", 50, "Radius of F.L.E.I.J.A.");
        MISSILE_RADIUS = intVal(b, "3.07_missileRadius", 100, "Radius of the nuclear missile");
        MIRV_RADIUS = intVal(b, "3.08_mirvRadius", 100, "Radius of a MIRV");
        FATMAN_RADIUS = intVal(b, "3.09_fatmanRadius", 35, "Radius of the Fatman Launcher");
        NUKA_RADIUS = intVal(b, "3.10_nukaRadius", 25, "Radius of the nuka grenade");
        ASCHRAB_RADIUS = intVal(b, "3.11_aSchrabRadius", 20, "Radius of dropped anti schrabidium");
        SOLINIUM_RADIUS = intVal(b, "3.12_soliniumRadius", 150, "Radius of the blue rinse");
        N2_RADIUS = intVal(b, "3.13_n2Radius", 200, "Radius of the N2 mine");
        b.pop();

        b.push("06_explosions");
        LIMIT_EXPLOSION_LIFESPAN = intVal(b, "6.00_limitExplosionLifespan", 0,
                "How long an explosion can be unloaded until it dies in seconds. Based of system time. 0 disables the effect");
        BLAST_SPEED = intVal(b, "6.01_blastSpeed", 1024,
                "Base speed of MK3 system (old and schrabidium) detonations (Blocks / tick)");
        MK5_BLAST_TIME = intVal(b, "6.02_mk5BlastTime", 50,
                "Minimum amount of milliseconds per tick allocated for mk5 chunk processing");
        FALLOUT_RANGE = intVal(b, "6.03_falloutRange", 100,
                "Radius of fallout area (base radius * value in percent)");
        FALLOUT_DELAY = intVal(b, "6.04_falloutDelay", 4,
                "How many ticks to wait for the next fallout chunk computation");
        ENABLE_CHUNK_LOADING = bool(b, "6.05_enableChunkLoading", true,
                "Allows all types of procedural explosions to keep the central chunk loaded and to generate new chunks.");
        EXPLOSION_ALGORITHM = intVal(b, "6.06_explosionAlgorithm", 2,
                "Configures the algorithm of mk5 explosion. 0 = Legacy, 1 = Threaded DDA, 2 = Threaded DDA with damage accumulation.");
        b.pop();

        b.push("11_tools");
        RECURSION_DEPTH = intVal(b, "11.00_recursionDepth", 1000,
                "Limits veinminer's recursive function. Usually not an issue, unless you're using bukkit which is especially sensitive for some reason.");
        RECURSION_STONE = bool(b, "11.01_recursionStone", false,
                "Determines whether veinminer can break stone");
        RECURSION_NETHERRACK = bool(b, "11.02_recursionNetherrack", false,
                "Determines whether veinminer can break netherrack");
        ABILITY_HAMMER = bool(b, "11.03_hammerAbility", true, "Allows AoE ability");
        ABILITY_VEIN = bool(b, "11.04_abilityVein", true, "Allows veinminer ability");
        ABILITY_LUCK = bool(b, "11.05_abilityLuck", true, "Allow luck (fortune) ability");
        ABILITY_SILK = bool(b, "11.06_abilitySilk", true, "Allow silk touch ability");
        ABILITY_FURNACE = bool(b, "11.07_abilityFurnace", true, "Allow auto-smelter ability");
        ABILITY_SHREDDER = bool(b, "11.08_abilityShredder", true, "Allow auto-shredder ability");
        ABILITY_CENTRIFUGE = bool(b, "11.09_abilityCentrifuge", true, "Allow auto-centrifuge ability");
        ABILITY_CRYSTALLIZER = bool(b, "11.10_abilityCrystallizer", true, "Allow auto-crystallizer ability");
        ABILITY_MERCURY = bool(b, "11.11_abilityMercury", true,
                "Allow mercury touch ability (digging redstone gives mercury)");
        ABILITY_EXPLOSION = bool(b, "11.12_abilityExplosion", true, "Allow explosion ability");
        b.pop();

        b.push("07_redstone_over_radio");
        ROR_ALLOW_PING = bool(b, "ROR_ALLOW_PING", true,
                "Whether a fresh RTTY signal 'ping' is answered with 'pong'");
        b.pop();

        b.push("07_missile_machines");
        CIWS_ACCURACY = intVal(b, "7.03_ciwsAccuracy", 50, "Additional modifier for CIWS accuracy");
        b.pop();

        SPEC = b.build();
    }

    private HbmConfig() { }

    private static ForgeConfigSpec.BooleanValue bool(ForgeConfigSpec.Builder b, String name, boolean def, String comment) {
        b.comment(comment);
        return b.define(name, def);
    }

    private static ForgeConfigSpec.ConfigValue<Integer> intVal(ForgeConfigSpec.Builder b, String name, int def, String comment) {
        b.comment(comment);
        return b.define(name, def);
    }

    private static ForgeConfigSpec.ConfigValue<Double> dbl(ForgeConfigSpec.Builder b, String name, double def, String comment) {
        b.comment(comment);
        return b.define(name, def);
    }

    private static ForgeConfigSpec.ConfigValue<List<? extends Integer>> chance(
            ForgeConfigSpec.Builder b, String name, List<Integer> def, String comment) {
        b.comment(comment);
        return b.defineList(name, def, o -> o instanceof Integer);
    }

    private static boolean bool(ForgeConfigSpec.BooleanValue v, boolean def) {
        try { return v.get(); } catch (RuntimeException e) { return def; }
    }

    private static int intVal(ForgeConfigSpec.ConfigValue<Integer> v, int def) {
        try {
            Integer value = v.get();
            return value == null ? def : value;
        } catch (RuntimeException e) { return def; }
    }

    private static double dbl(ForgeConfigSpec.ConfigValue<Double> v, double def) {
        try {
            Double value = v.get();
            return value == null ? def : value;
        } catch (RuntimeException e) { return def; }
    }

    private static int[] chance(ForgeConfigSpec.ConfigValue<List<? extends Integer>> v, int[] def) {
        try {
            List<? extends Integer> list = v.get();
            if (list == null || list.size() != 3) return def.clone();
            return new int[]{list.get(0), list.get(1), list.get(2)};
        } catch (RuntimeException e) { return def.clone(); }
    }

    // General / 528 / LBSM, with the original load-time forcing applied at read time.

    public static boolean enableMyceliumSpread() { return bool(ENABLE_MYCELIUM_SPREAD, false); }
    public static boolean enableExpensiveMode() { return bool(ENABLE_EXPENSIVE_MODE, false); }

    /** {@code GeneralConfig.trueExp()}; the 1.7.10 {@code PrecAssRecipes.modified} flag has no port equivalent. */
    public static boolean trueExp() { return enableExpensiveMode(); }

    public static boolean enable528() { return bool(ENABLE_528, false); }
    public static boolean enable528ReasimBoilers() { return enable528() && bool(X528_FORCE_REASIM_BOILERS, true); }
    public static boolean enable528ColtanDeposit() { return bool(X528_ENABLE_COLTAN_DEPOSIT, true); }
    public static boolean enable528ColtanSpawn() { return bool(X528_ENABLE_COLTAN_SPAWNING, false); }
    public static boolean enable528BosniaSimulator() { return enable528() && bool(X528_ENABLE_BOSNIA_SIMULATOR, true); }
    public static boolean enable528NetherBurn() { return enable528() && bool(X528_ENABLE_NETHER_BURN, true); }
    public static boolean enable528PressurizedRecipes() { return enable528() && bool(X528_ENABLE_PRESSURIZED_RECIPES, true); }
    public static boolean enable528ExplosiveEnergistics() { return enable528() && bool(X528_ENABLE_EXPLOSIVE_ENERGISTICS, true); }
    public static boolean enable528MachineGravity() { return enable528() && bool(X528_ENABLE_MACHINE_GRAVITY, true); }
    public static int coltanRate() { return intVal(X528_ORE_COLTAN_FREQUENCY, 2); }

    /** {@code GeneralConfig.true528()}, on the effective (post-forcing) sub-flag values. */
    public static boolean true528() {
        return enable528() && enable528ReasimBoilers() && !enable528ColtanSpawn() && enable528BosniaSimulator()
                && enable528NetherBurn() && enable528PressurizedRecipes() && enable528ExplosiveEnergistics()
                && enable528MachineGravity() && coltanRate() <= 2;
    }

    /** {@code GeneralConfig.enableLBSM} after its load-time forcing: off whenever 528 is on. */
    public static boolean enableLBSM() { return !enable528() && bool(ENABLE_LBSM, false); }
    public static boolean enableLBSMShorterDecay() { return bool(LBSM_SHORT_DECAY, true); }
    public static boolean enableLBSMSimpleArmorRecipes() { return bool(LBSM_SIMPLE_ARMOR, true); }
    public static boolean enableLBSMSimpleToolRecipes() { return bool(LBSM_SIMPLE_TOOL, true); }
    public static boolean enableLBSMSimpleAlloy() { return bool(LBSM_SIMPLE_ALLOY, true); }
    public static boolean enableLBSMSimpleChemistry() { return bool(LBSM_SIMPLE_CHEMISTRY, true); }
    public static boolean enableLBSMSimpleCentrifuge() { return bool(LBSM_SIMPLE_CENTRIFUGE, true); }
    public static boolean enableLBSMUnlockAnvil() { return bool(LBSM_UNLOCK_ANVIL, true); }
    public static boolean enableLBSMSimpleCrafting() { return bool(LBSM_SIMPLE_CRAFTING, true); }
    public static boolean enableLBSMSimpleMedicineRecipes() { return bool(LBSM_SIMPLE_MEDICINE, true); }
    public static boolean enableLBSMSafeCrates() { return bool(LBSM_SAFE_CRATES, true); }
    public static boolean enableLBSMSafeMEDrives() { return bool(LBSM_SAFE_ME_DRIVES, true); }
    public static int schrabRate() { return intVal(LBSM_SCHRAB_ORE_RATE, 20); }

    /** {@code VersatileConfig.getSchrabOreChance()}. */
    public static int schrabOreChance() { return enableLBSM() ? schrabRate() : 250; }

    // Machines / VersatileConfig RTG and decay formulas.

    public static boolean doRTGsDecay() { return bool(DO_RTGS_DECAY, true); }
    public static boolean scaleRTGPowerRaw() { return bool(SCALE_RTG_POWER, false); }

    /** {@code VersatileConfig.rtgDecay()}: {@code enable528 || doRTGsDecay}. */
    public static boolean rtgDecay() { return enable528() || doRTGsDecay(); }

    /** {@code VersatileConfig.scaleRTGPower()}: {@code enable528 || scaleRTGPower}. */
    public static boolean scaleRTGPower() { return enable528() || scaleRTGPowerRaw(); }

    /** {@code VersatileConfig.getLongDecayChance()}; minute = 1200, hour = 60 * minute. */
    public static int longDecayChance() {
        int minute = 60 * 20;
        int hour = 60 * minute;
        return enable528() ? 15 * hour : (enableLBSM() && enableLBSMShorterDecay()) ? 15 * minute : 3 * hour;
    }

    /** {@code VersatileConfig.getShortDecayChance()}. */
    public static int shortDecayChance() {
        int minute = 60 * 20;
        int hour = 60 * minute;
        return enable528() ? 3 * hour : (enableLBSM() && enableLBSMShorterDecay()) ? 3 * minute : 15 * minute;
    }

    // Mobs / glyphids, with the rampant load-time forcing applied at read time.

    /**
     * {@code WorldConfig.jungleStructure} ({@code 4.23_jungleDungeonSpawn}, default 2000).
     * Negative values fall back to the original {@code CommonConfig.setDefZero(value, 1000)}
     * default 1000; zero keeps the original "disabled" meaning.
     */
    public static int jungleDungeonSpawn() {
        int value = intVal(JUNGLE_DUNGEON_SPAWN, 2000);
        return value < 0 ? 1000 : value;
    }

    public static boolean enableHives() { return bool(ENABLE_HIVES, true); }

    /** {@code MobConfig.hiveSpawn}; non-positive values fall back to 256 (the original {@code setDef} guard). */
    public static int hiveSpawn() {
        int value = intVal(HIVE_SPAWN, 256);
        return value <= 0 ? 256 : value;
    }

    public static double scoutThreshold() { return rampantMode() ? 0.1D : dbl(SCOUT_THRESHOLD, 1D); }
    public static double spawnMax() { return dbl(SPAWN_MAX, 50D); }
    public static double targetingThreshold() { return dbl(TARGETING_THRESHOLD, 1D); }
    public static int scoutSwarmSpawnChance() { return rampantMode() ? 1 : intVal(SCOUT_SWARM_SPAWN, 3); }
    public static int largeHiveChance() { return intVal(LARGE_HIVE_CHANCE, 5); }
    public static int largeHiveThreshold() { return intVal(LARGE_HIVE_THRESHOLD, 20); }
    public static boolean waypointDebug() { return bool(WAYPOINT_DEBUG, false); }
    public static int baseSwarmSize() { return intVal(BASE_SWARM_SIZE, 5); }
    public static double swarmScalingMult() { return dbl(SWARM_SCALING_MULT, 1.2D); }
    public static int sootStep() { return intVal(SOOT_STEP, 50); }

    /** {@code MobConfig.swarmCooldown}: the config stores seconds, the field held ticks ({@code value * 20}). */
    public static int swarmCooldown() { return intVal(SWARM_COOLDOWN_SECONDS, 120) * 20; }

    public static int[] glyphidChance() { return chance(GLYPHID_CHANCE, new int[]{50, -45, 0}); }
    public static int[] brawlerChance() { return chance(BRAWLER_CHANCE, new int[]{10, 30, 1}); }

    /** Rampant mode zeroes a bombardier minimum soot of exactly 1, as in the original load. */
    public static int[] bombardierChance() {
        int[] chance = chance(BOMBARDIER_CHANCE, new int[]{20, -15, 1});
        if (rampantMode() && chance[2] == 1) chance[2] = 0;
        return chance;
    }

    public static int[] blasterChance() { return chance(BLASTER_CHANCE, new int[]{-5, 40, 5}); }
    public static int[] diggerChance() { return chance(DIGGER_CHANCE, new int[]{-15, 25, 5}); }
    public static int[] behemothChance() { return chance(BEHEMOTH_CHANCE, new int[]{-30, 45, 10}); }
    public static int[] brendaChance() { return chance(BRENDA_CHANCE, new int[]{-50, 60, 20}); }
    public static int[] johnsonChance() { return chance(JOHNSON_CHANCE, new int[]{-50, 60, 50}); }

    public static boolean rampantMode() { return bool(RAMPANT_MODE, false); }
    public static boolean rampantNaturalScoutSpawn() { return rampantMode() || bool(RAMPANT_SCOUT_SPAWN, false); }
    public static double rampantScoutSpawnThresh() { return dbl(RAMPANT_SCOUT_SPAWN_THRESH, 13D); }
    public static int rampantScoutSpawnChance() { return intVal(RAMPANT_SCOUT_SPAWN_CHANCE, 1400); }
    public static boolean rampantExtendedTargeting() { return rampantMode() || bool(RAMPANT_EXTENDED_TARGETING, false); }
    public static boolean rampantDig() { return rampantMode() || bool(RAMPANT_DIG, false); }
    public static boolean rampantGlyphidGuidance() { return rampantMode() || bool(RAMPANT_GLYPHID_GUIDANCE, false); }
    public static double rampantSmokeStackOverride() { return dbl(RAMPANT_SMOKE_STACK_OVERRIDE, 0.4D); }
    public static boolean scoutInitialSpawn() { return bool(SCOUT_INITIAL_SPAWN, false); }

    /** {@code MobConfig.pollutionMult} after the rampant adjustment (a configured 1 becomes 3). */
    public static double pollutionMult() {
        double value = dbl(POLLUTION_MULT, 1D);
        return rampantMode() && value == 1D ? 3D : value;
    }

    /** {@code MobConfig.trueRam()}, on the effective values. */
    public static boolean trueRam() {
        return rampantMode() && rampantNaturalScoutSpawn() && scoutThreshold() <= 0.1D
                && rampantExtendedTargeting() && rampantDig() && rampantGlyphidGuidance();
    }

    // Radiation / hazard / pollution.

    public static int fogRad() { return intVal(FOG_RAD, 100); }

    /** {@code RadiationConfig.fogCh} after its {@code setDef(fogCh, 20)} guard. */
    public static int fogCh() {
        int value = intVal(FOG_CH, 20);
        return value <= 0 ? 20 : value;
    }

    public static double hellRad() { return dbl(HELL_RAD, 0.1D); }
    public static boolean worldRadEffects() { return bool(WORLD_RAD_EFFECTS, true); }
    public static int worldRad() { return intVal(WORLD_RAD, 10); }
    public static int worldRadThreshold() { return intVal(WORLD_RAD_THRESHOLD, 20); }
    public static boolean cleanupDeadDirt() { return bool(CLEANUP_DEAD_DIRT, false); }
    public static boolean enableContamination() { return bool(ENABLE_CONTAMINATION, true); }
    public static boolean enableChunkRads() { return bool(ENABLE_CHUNK_RADS, true); }
    public static boolean enablePRISM() { return bool(ENABLE_PRISM, false); }
    public static boolean disableAsbestos() { return bool(DISABLE_ASBESTOS, false); }
    public static boolean disableCoal() { return bool(DISABLE_COALDUST, false); }
    public static boolean disableHot() { return bool(DISABLE_HOT, false); }
    public static boolean disableExplosive() { return bool(DISABLE_EXPLOSIVE, false); }
    public static boolean disableHydroactive() { return bool(DISABLE_HYDROACTIVE, false); }
    public static boolean disableBlinding() { return bool(DISABLE_BLINDING, false); }
    public static boolean disableFibrosis() { return bool(DISABLE_FIBROSIS, false); }
    public static boolean enablePollution() { return bool(ENABLE_POLLUTION, true); }
    public static boolean enableLeadFromBlocks() { return bool(ENABLE_LEAD_FROM_BLOCKS, true); }
    public static boolean enableLeadPoisoning() { return bool(ENABLE_LEAD_POISONING, true); }
    public static boolean enableSootFog() { return bool(ENABLE_SOOT_FOG, true); }
    public static boolean enablePoison() { return bool(ENABLE_POISON, true); }
    public static double buffMobThreshold() { return dbl(BUFF_MOB_THRESHOLD, 15D); }

    /** {@code RadiationConfig.sootFogThreshold} after the rampant load-time multiplication. */
    public static double sootFogThreshold() {
        double value = dbl(SOOT_FOG_THRESHOLD, 35D);
        return rampantMode() ? value * pollutionMult() : value;
    }

    public static double sootFogDivisor() { return dbl(SOOT_FOG_DIVISOR, 120D); }
    public static double smokeStackSootMult() { return dbl(SMOKE_STACK_SOOT_MULT, 0.8D); }

    // Bombs / explosions.

    public static int gadgetRadius() { return intVal(GADGET_RADIUS, 150); }
    public static int boyRadius() { return intVal(BOY_RADIUS, 120); }
    public static int manRadius() { return intVal(MAN_RADIUS, 175); }
    public static int mikeRadius() { return intVal(MIKE_RADIUS, 250); }
    public static int tsarRadius() { return intVal(TSAR_RADIUS, 500); }
    public static int prototypeRadius() { return intVal(PROTOTYPE_RADIUS, 150); }
    public static int fleijaRadius() { return intVal(FLEIJA_RADIUS, 50); }
    public static int missileRadius() { return intVal(MISSILE_RADIUS, 100); }
    public static int mirvRadius() { return intVal(MIRV_RADIUS, 100); }
    public static int fatmanRadius() { return intVal(FATMAN_RADIUS, 35); }
    public static int nukaRadius() { return intVal(NUKA_RADIUS, 25); }
    public static int aSchrabRadius() { return intVal(ASCHRAB_RADIUS, 20); }
    public static int soliniumRadius() { return intVal(SOLINIUM_RADIUS, 150); }
    public static int n2Radius() { return intVal(N2_RADIUS, 200); }
    public static int limitExplosionLifespan() { return intVal(LIMIT_EXPLOSION_LIFESPAN, 0); }
    public static int blastSpeed() { return intVal(BLAST_SPEED, 1024); }
    public static int mk5() { return intVal(MK5_BLAST_TIME, 50); }
    public static int falloutRange() { return intVal(FALLOUT_RANGE, 100); }
    public static int falloutDelay() { return intVal(FALLOUT_DELAY, 4); }
    public static boolean chunkLoading() { return bool(ENABLE_CHUNK_LOADING, true); }
    public static int explosionAlgorithm() { return intVal(EXPLOSION_ALGORITHM, 2); }

    // Tools. The ability framework reads the mutable ToolAbilityConfig fields, so the central
    // values are copied there on config load (see ConfigRegistration).

    public static int recursionDepth() { return intVal(RECURSION_DEPTH, 1000); }
    public static boolean recursiveStone() { return bool(RECURSION_STONE, false); }
    public static boolean recursiveNetherrack() { return bool(RECURSION_NETHERRACK, false); }
    public static boolean abilityHammer() { return bool(ABILITY_HAMMER, true); }
    public static boolean abilityVein() { return bool(ABILITY_VEIN, true); }
    public static boolean abilityLuck() { return bool(ABILITY_LUCK, true); }
    public static boolean abilitySilk() { return bool(ABILITY_SILK, true); }
    public static boolean abilityFurnace() { return bool(ABILITY_FURNACE, true); }
    public static boolean abilityShredder() { return bool(ABILITY_SHREDDER, true); }
    public static boolean abilityCentrifuge() { return bool(ABILITY_CENTRIFUGE, true); }
    public static boolean abilityCrystallizer() { return bool(ABILITY_CRYSTALLIZER, true); }
    public static boolean abilityMercury() { return bool(ABILITY_MERCURY, true); }
    public static boolean abilityExplosion() { return bool(ABILITY_EXPLOSION, true); }

    /** Copies the central tool values into the mutable fields the ability framework reads. */
    public static void syncToolAbilityConfig() {
        ToolAbilityConfig.recursionDepth = recursionDepth();
        ToolAbilityConfig.recursiveStone = recursiveStone();
        ToolAbilityConfig.recursiveNetherrack = recursiveNetherrack();
        ToolAbilityConfig.abilityHammer = abilityHammer();
        ToolAbilityConfig.abilityVein = abilityVein();
        ToolAbilityConfig.abilityLuck = abilityLuck();
        ToolAbilityConfig.abilitySilk = abilitySilk();
        ToolAbilityConfig.abilityFurnace = abilityFurnace();
        ToolAbilityConfig.abilityExplosion = abilityExplosion();
    }

    // Weapons.

    /** Original {@code ServerConfig.ROR_ALLOW_PING} (default true). */
    public static boolean rorAllowPing() { return bool(ROR_ALLOW_PING, true); }

    public static int ciwsAccuracy() { return intVal(CIWS_ACCURACY, 50); }
}
