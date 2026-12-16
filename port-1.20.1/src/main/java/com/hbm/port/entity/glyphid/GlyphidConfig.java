package com.hbm.port.entity.glyphid;

/**
 * Compile-time replacement for the glyphid half of {@code com.hbm.config.MobConfig}.
 *
 * <p>Since the config1 slice the runtime values are read from
 * {@code com.hbm.port.config.HbmConfig} ({@code hbm.toml}); these constants remain as the
 * documented original defaults (and the spawner table's compiled-in copy). Where the field
 * initializer and the {@code createConfig...} default disagree, the configuration default is
 * used, exactly like {@code PollutionConfig} documents for {@code MobConfig.pollutionMult}.
 * That affects {@code rampantScoutSpawnThresh} (field 14, config 13) and
 * {@code targetingThreshold} (field 1, config 1). Note {@link #LARGE_HIVE_THRESHOLD} keeps the
 * field initializer 30 here, while the config default (and {@code HbmConfig}) is 20; the
 * constant is not consulted by any ported path.</p>
 */
public final class GlyphidConfig {
    /** {@code MobConfig.waypointDebug}: draws waypoints as particle towers. Not ported. */
    public static final boolean WAYPOINT_DEBUG = false;
    /** {@code MobConfig.largeHiveChance}, runtime default {@code 5}: 1/x chance for a large hive. */
    public static final int LARGE_HIVE_CHANCE = 5;
    /** {@code MobConfig.largeHiveThreshold}: soot threshold for a large hive. */
    public static final int LARGE_HIVE_THRESHOLD = 30;
    /** {@code MobConfig.rampantExtendedTargetting}: always use the 128 block targeting range. */
    public static final boolean RAMPANT_EXTENDED_TARGETING = false;
    /** {@code MobConfig.rampantDig}: glyphids can dig toward waypoints. */
    public static final boolean RAMPANT_DIG = false;
    /** {@code MobConfig.rampantGlyphidGuidance}: scouts expand toward the player's base. */
    public static final boolean RAMPANT_GLYPHID_GUIDANCE = false;
    /** {@code MobConfig.rampantNaturalScoutSpawn}: scouts spawn naturally in polluted chunks. */
    public static final boolean RAMPANT_NATURAL_SCOUT_SPAWN = false;
    /** {@code MobConfig.rampantScoutSpawnChance}: 1/x per spawn attempt. */
    public static final int RAMPANT_SCOUT_SPAWN_CHANCE = 1_400;
    /** {@code MobConfig.rampantScoutSpawnThresh}, runtime default {@code 13}. */
    public static final double RAMPANT_SCOUT_SPAWN_THRESHOLD = 13D;
    /** {@code MobConfig.targetingThreshold}, runtime default {@code 1}. */
    public static final double TARGETING_THRESHOLD = 1D;
    /** {@code MobConfig.enableHives}: the hive world feature lives in a later stage. */
    public static final boolean ENABLE_HIVES = true;
    /** {@code MobConfig.hiveSpawn}: average chunks per worldgen hive. */
    public static final int HIVE_SPAWN = 256;

    /* Hive spawner, all values are the MobConfig runtime defaults the configuration applies. */
    /** {@code MobConfig.scoutThreshold}. */
    public static final double SCOUT_THRESHOLD = 1D;
    /** {@code MobConfig.scoutSwarmSpawnChance}. */
    public static final int SCOUT_SWARM_SPAWN_CHANCE = 3;
    /** {@code MobConfig.swarmCooldown}: 120 seconds in ticks. */
    public static final int SWARM_COOLDOWN = 120 * 20;
    /** {@code MobConfig.baseSwarmSize}. */
    public static final int BASE_SWARM_SIZE = 5;
    /** {@code MobConfig.swarmScalingMult}. */
    public static final double SWARM_SCALING_MULT = 1.2D;
    /** {@code MobConfig.sootStep}. */
    public static final int SOOT_STEP = 50;
    /** {@code MobConfig.spawnMax}. */
    public static final double SPAWN_MAX = 50D;

    /** {@code MobConfig.glyphidChance}: base chance, soot modifier, minimum soot. */
    public static final int[] GLYPHID_CHANCE = {50, -45, 0};
    /** {@code MobConfig.brawlerChance}. */
    public static final int[] BRAWLER_CHANCE = {10, 30, 1};
    /** {@code MobConfig.bombardierChance}. */
    public static final int[] BOMBARDIER_CHANCE = {20, -15, 1};
    /** {@code MobConfig.blasterChance}. */
    public static final int[] BLASTER_CHANCE = {-5, 40, 5};
    /** {@code MobConfig.diggerChance}. */
    public static final int[] DIGGER_CHANCE = {-15, 25, 5};
    /** {@code MobConfig.behemothChance}. */
    public static final int[] BEHEMOTH_CHANCE = {-30, 45, 10};
    /** {@code MobConfig.brendaChance}. */
    public static final int[] BRENDA_CHANCE = {-50, 60, 20};
    /** {@code MobConfig.johnsonChance}. */
    public static final int[] JOHNSON_CHANCE = {-50, 60, 50};

    private GlyphidConfig() { }
}
