package com.hbm.port.pollution;

/**
 * Compile-time replacement for the pollution half of {@code com.hbm.config.RadiationConfig} and
 * {@code com.hbm.config.MobConfig}. Since the config1 slice the runtime values are read from
 * {@code com.hbm.port.config.HbmConfig} ({@code hbm.toml}); these constants remain as the
 * documented original defaults (and {@link #MAX_POLLUTION}, which is not a config value).
 *
 * <p>{@code MobConfig.pollutionMult} is initialised to {@code 3} in the field declaration but is
 * replaced by {@code createConfigDouble(..., 1)} during pre-init, so the value a running 1.7.10
 * server uses is {@code 1}. That runtime default is the constant here. The {@code 3} field
 * initializer only applies before the config is read and is therefore not reproduced.</p>
 */
public final class PollutionConfig {
    /** {@code RadiationConfig.enablePollution}. */
    public static final boolean ENABLE_POLLUTION = true;
    /** {@code RadiationConfig.buffMobThreshold}: soot required to buff naturally spawning mobs. */
    public static final double BUFF_MOB_THRESHOLD = 15D;
    /** {@code RadiationConfig.sootFogThreshold}: soot required for smog. Unused, no fog yet. */
    public static final double SOOT_FOG_THRESHOLD = 35D;
    /** {@code RadiationConfig.enablePoison}: the poison part of {@code handlePollution}. */
    public static final boolean ENABLE_POISON = true;
    /** {@code RadiationConfig.enableLeadPoisoning}: the heavy-metal effect is not ported. */
    public static final boolean ENABLE_LEAD_POISONING = true;
    /** {@code MobConfig.pollutionMult}, runtime default {@code 1}. */
    public static final float POLLUTION_MULTIPLIER = 1F;
    /** {@code PollutionHandler}'s hard ceiling for one pollutant in one chunk. */
    public static final float MAX_POLLUTION = 10_000F;

    private PollutionConfig() { }
}
