package com.hbm.port.entity.glyphid;

/**
 * Compile-time replacement for the glyphid half of {@code com.hbm.config.MobConfig}.
 *
 * <p>The port has no configuration file, so the values are the runtime defaults the original
 * Forge configuration applies during pre-init. Where the field initializer and the
 * {@code createConfig...} default disagree, the configuration default is used, exactly like
 * {@code PollutionConfig} documents for {@code MobConfig.pollutionMult}. That affects
 * {@code rampantScoutSpawnThresh} (field 14, config 13) and {@code targetingThreshold}
 * (field 1, config 1).</p>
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

    private GlyphidConfig() { }
}
