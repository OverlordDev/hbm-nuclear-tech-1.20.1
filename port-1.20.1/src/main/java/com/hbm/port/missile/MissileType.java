package com.hbm.port.missile;

import com.hbm.port.missile.MissileItem.MissileFormFactor;
import com.hbm.port.missile.MissileItem.MissileFuel;
import com.hbm.port.missile.MissileItem.MissileTier;

/**
 * The conventional tier 0..2 missiles of {@code ModItems}, one row each, with the original
 * {@code ItemMissile} form factor, tier, fuel and fuel capacity and the original warhead values
 * from {@code EntityMissileTier0/1/2}.
 *
 * <p>The warhead values are the arguments of the original impact code, not an approximation:
 * {@link #radius} is the {@code strength} handed to {@code ExplosionVNT}/{@code createExplosion},
 * {@link #resolution} is the {@code BlockAllocatorStandard} ray count (0 where the original used
 * the vanilla explosion), {@link #fire} is the {@code BlockMutatorFire}/flammable-ignition flag
 * and {@link #count} is the buster stage count or the cluster submunition count.</p>
 *
 * <p>Not in this table: {@code missile_micro} (nuclear), {@code missile_schrabidium},
 * {@code missile_bhole}, {@code missile_taint}, {@code missile_emp}, {@code missile_emp_strong},
 * the tier 3/4 family and every custom-assembly missile. They depend on systems this stage does
 * not port and are listed in {@code merge/missiles/NOTES.md}.</p>
 */
public enum MissileType implements MissileProfile {
    /** {@code EntityMissileTest}: 50 block sellafield conversion, no explosion. */
    TEST("missile_test", MissileTier.TIER0, MissileFormFactor.MICRO, MissileFuel.SOLID,
            Effect.SELLAFIELD, 50F, 0, false, 0),
    /** {@code EntityMissileGeneric}: {@code explodeStandard(15F, 24, false)}. */
    GENERIC("missile_generic", MissileTier.TIER1, MissileFormFactor.V2, MissileFuel.ETHANOL_PEROXIDE,
            Effect.STANDARD, 15F, 24, false, 0),
    /** {@code EntityMissileDecoy}: {@code newExplosion(4F, false, false)}. */
    DECOY("missile_decoy", MissileTier.TIER1, MissileFormFactor.V2, MissileFuel.ETHANOL_PEROXIDE,
            Effect.VANILLA, 4F, 0, false, 0),
    /** {@code EntityMissileIncendiary}: {@code explodeStandard(15F, 24, true)}. */
    INCENDIARY("missile_incendiary", MissileTier.TIER1, MissileFormFactor.V2, MissileFuel.ETHANOL_PEROXIDE,
            Effect.STANDARD, 15F, 24, true, 0),
    /** {@code EntityMissileCluster}: 5F primary + {@code ExplosionChaos.cluster(..., 25, ...)}. */
    CLUSTER("missile_cluster", MissileTier.TIER1, MissileFormFactor.V2, MissileFuel.ETHANOL_PEROXIDE,
            Effect.CLUSTER, 5F, 0, true, 25),
    /** {@code EntityMissileBunkerBuster}: 15 x 5F explosions, one per block downwards. */
    BUSTER("missile_buster", MissileTier.TIER1, MissileFormFactor.V2, MissileFuel.ETHANOL_PEROXIDE,
            Effect.BUSTER, 5F, 0, true, 15),
    /** {@code EntityMissileStrong}: {@code explodeStandard(30F, 32, false)}. */
    STRONG("missile_strong", MissileTier.TIER2, MissileFormFactor.STRONG, MissileFuel.KEROSENE_PEROXIDE,
            Effect.STANDARD, 30F, 32, false, 0),
    /** {@code EntityMissileIncendiaryStrong}: {@code explodeStandard(30F, 32, true)} + ignite 25. */
    INCENDIARY_STRONG("missile_incendiary_strong", MissileTier.TIER2, MissileFormFactor.STRONG,
            MissileFuel.KEROSENE_PEROXIDE, Effect.STANDARD, 30F, 32, true, 0),
    /** {@code EntityMissileClusterStrong}: 15F primary + 50 submunitions. */
    CLUSTER_STRONG("missile_cluster_strong", MissileTier.TIER2, MissileFormFactor.STRONG,
            MissileFuel.KEROSENE_PEROXIDE, Effect.CLUSTER, 15F, 0, true, 50),
    /** {@code EntityMissileBusterStrong}: 20 x 7.5F explosions, one per block downwards. */
    BUSTER_STRONG("missile_buster_strong", MissileTier.TIER2, MissileFormFactor.STRONG,
            MissileFuel.KEROSENE_PEROXIDE, Effect.BUSTER, 7.5F, 0, true, 20);

    /** How the original {@code onMissileImpact} dispatches the warhead. */
    public enum Effect { SELLAFIELD, STANDARD, VANILLA, CLUSTER, BUSTER, DRILL, NUKE, MIRV, VOLCANO,
        ABM, EMP_WAVE, EMP_LOGIC, TAINT, MICRO_NUKE, BLACKHOLE, SCHRABIDIUM, SHUTTLE }

    private final String id;
    private final MissileTier tier;
    private final MissileFormFactor formFactor;
    private final MissileFuel fuel;
    private final Effect effect;
    private final float radius;
    private final int resolution;
    private final boolean fire;
    private final int count;

    MissileType(String id, MissileTier tier, MissileFormFactor formFactor, MissileFuel fuel,
            Effect effect, float radius, int resolution, boolean fire, int count) {
        this.id = id;
        this.tier = tier;
        this.formFactor = formFactor;
        this.fuel = fuel;
        this.effect = effect;
        this.radius = radius;
        this.resolution = resolution;
        this.fire = fire;
        this.count = count;
    }

    public String id() { return this.id; }
    public MissileTier tier() { return this.tier; }
    public MissileFormFactor formFactor() { return this.formFactor; }
    public MissileFuel fuel() { return this.fuel; }
    public int fuelCap() { return this.fuel.defaultCap; }
    public Effect effect() { return this.effect; }
    public float radius() { return this.radius; }
    public int resolution() { return this.resolution; }
    public boolean fire() { return this.fire; }
    public int count() { return this.count; }
    public boolean launchable() { return true; }
    public boolean isCluster() { return this.effect == Effect.CLUSTER; }

    /** Entity data and NBT use the enum ordinal, which is stable because the table is fixed. */
    public static MissileType byId(int id) {
        MissileType[] values = values();
        return id >= 0 && id < values.length ? values[id] : GENERIC;
    }
}
