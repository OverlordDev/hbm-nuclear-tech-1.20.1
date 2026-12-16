package com.hbm.port.nuke;

/**
 * Compile-time replacement for the nuclear part of {@code com.hbm.config.BombConfig}. As with the
 * other ported config slices the original Forge configuration values are kept as constants; only
 * the entries the MK5 explosion, the fallout rain and the tier 4 warheads read are carried over,
 * with the exact 1.7.10 defaults. Since the config1 slice the runtime-evaluated reads (MK5
 * budget, fallout range/delay, second-stage bomb radii, MK3 blast speed) go through
 * {@code com.hbm.port.config.HbmConfig}; the enum-captured radii ({@code NukeBombKind},
 * {@code Missile4Type}) keep these constants, matching their registration-time capture.
 *
 * <p>The radius table is the original {@code BombConfig} default column. The tier 4 warheads use
 * {@link #MISSILE_RADIUS} (100) and, for the thermonuclear missile, {@code MISSILE_RADIUS * 2}
 * exactly like {@code EntityMissileTier4}. {@link #MIRV_RADIUS} (100) exists in the original config
 * but is not read by {@code EntityMissileTier4} - the MIRV row doubles the missile radius instead -
 * so it is carried over for reference only.</p>
 */
public final class NukeConfig {
    /** {@code BombConfig.gadgetRadius}. */
    public static final int GADGET_RADIUS = 150;
    /** {@code BombConfig.boyRadius}. */
    public static final int BOY_RADIUS = 120;
    /** {@code BombConfig.manRadius}. */
    public static final int MAN_RADIUS = 175;
    /** {@code BombConfig.mikeRadius}. */
    public static final int MIKE_RADIUS = 250;
    /** {@code BombConfig.tsarRadius}. */
    public static final int TSAR_RADIUS = 500;
    /** {@code BombConfig.prototypeRadius}. */
    public static final int PROTOTYPE_RADIUS = 150;
    /** {@code BombConfig.fleijaRadius}. */
    public static final int FLEIJA_RADIUS = 50;
    /** {@code BombConfig.soliniumRadius}. */
    public static final int SOLINIUM_RADIUS = 150;
    /** {@code BombConfig.n2Radius}. */
    public static final int N2_RADIUS = 200;
    /** {@code BombConfig.missileRadius}: radius of the tier 4 nuclear missile. */
    public static final int MISSILE_RADIUS = 100;
    /** {@code BombConfig.mirvRadius}: carried over, the MIRV entity does not read it. */
    public static final int MIRV_RADIUS = 100;
    /** {@code BombConfig.fatmanRadius}. */
    public static final int FATMAN_RADIUS = 35;
    /** {@code BombConfig.nukaRadius}. */
    public static final int NUKA_RADIUS = 25;
    /** {@code BombConfig.aSchrabRadius}. */
    public static final int ASCHRAB_RADIUS = 20;

    /** {@code BombConfig.mk5}: milliseconds per tick handed to the ray cache/destruction pass. */
    public static final int MK5_BUDGET_MS = 50;
    /** {@code BombConfig.falloutRange}: percent of the fallout radius. */
    public static final int FALLOUT_RANGE = 100;
    /** {@code BombConfig.fDelay}: ticks between two fallout chunk computations. */
    public static final int FALLOUT_DELAY = 4;
    /** {@code EntityMissileTier4.EntityMissileDoomsday}: {@code moreFallout(100)}. */
    public static final int DOOMSDAY_FALLOUT_ADD = 100;

    /**
     * Chunk radiation deposited at ground zero (and, once, per fallout chunk the rain processes).
     *
     * <p>The 1.7.10 MK5 wrote no chunk radiation at all: it contaminated entities in
     * {@code radiate} and left the long lived contamination to the fallout blocks. The port has a
     * chunk radiation system ({@code RadiationData}) and the slice contract asks the nuke to feed
     * it, so the value is derived from the original hazard table rather than picked: the fallout
     * block's hazard is {@code HazardRegistry.fo * powder * 2} = 10 * 3 * 2 = 60 RAD, and every
     * original hazard block emits {@code hazard * 0.1} per 20 ticks
     * ({@code BlockHazard}/{@code BlockHazardFalling}), i.e. 6 RAD. It is deposited once per
     * affected chunk instead of once per fallout block so a dense fallout field cannot stack into
     * an unbounded reading. Documented in {@code merge/nuke/NOTES.md}.</p>
     */
    public static final float FALLOUT_CHUNK_RAD = 6.0F;

    /** {@code ExplosionNukeGeneric.dealDamage(..., 250F)}: the blast's maximum entity damage. */
    public static final float BLAST_MAX_DAMAGE = 250F;
    /** {@code EntityNukeExplosionMK5.radiate}: the 2.5M RAD/source strength of the first pulse. */
    public static final float BLAST_RADIATION = 2_500_000F;

    private NukeConfig() { }
}
