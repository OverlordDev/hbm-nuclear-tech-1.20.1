package com.hbm.port.radiation;

/**
 * Compile-time replacement for {@code com.hbm.config.RadiationConfig}. The 1.7.10 values are the
 * defaults of the original Forge configuration; the port has no configuration file yet, so they
 * are kept as constants. Only the settings that influence radiation damage or exposure are used:
 * {@link #ENABLE_CONTAMINATION}, {@link #ENABLE_CHUNK_RADIATION}, {@link #HELL_RADIATION},
 * {@link #MAX_CHUNK_RADIATION} and {@link #MAX_ENTITY_RADIATION}. The fog and world-destruction
 * constants are carried over for documentation but their systems are not ported in this slice.
 */
public final class RadiationConfig {
    /** {@code ChunkRadiationHandlerSimple.maxRad}. */
    public static final float MAX_CHUNK_RADIATION = 100_000F;
    /** {@code HbmLivingProps.incrementRadiation}'s hard ceiling. */
    public static final float MAX_ENTITY_RADIATION = 2500F;

    /** {@code RadiationConfig.enableContamination}. */
    public static final boolean ENABLE_CONTAMINATION = true;
    /** {@code RadiationConfig.enableChunkRads}. */
    public static final boolean ENABLE_CHUNK_RADIATION = true;

    /** {@code RadiationConfig.fogRad} - unused, the radiation fog is not ported. */
    public static final int FOG_RADIATION = 100;
    /** {@code RadiationConfig.fogCh} - unused, the radiation fog is not ported. */
    public static final int FOG_CHANCE = 20;
    /** {@code RadiationConfig.hellRad}: minimum ambient RAD/s in the nether. */
    public static final double HELL_RADIATION = 0.1D;

    /** {@code RadiationConfig.worldRad} - unused, world destruction is not ported. */
    public static final int WORLD_RADIATION = 10;
    /** {@code RadiationConfig.worldRadThreshold} - unused, world destruction is not ported. */
    public static final int WORLD_RADIATION_THRESHOLD = 20;
    /** {@code RadiationConfig.worldRadEffects} - unused, world destruction is not ported. */
    public static final boolean WORLD_RADIATION_EFFECTS = true;

    private RadiationConfig() { }
}
