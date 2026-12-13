package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.MissileItem.MissileFormFactor;
import com.hbm.port.missile.MissileItem.MissileFuel;
import com.hbm.port.missile.MissileItem.MissileTier;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * The tier 3 missiles of {@code ModItems} and {@code EntityMissileTier3}: the four large
 * conventional warheads, one row each, with the original item metadata and the exact arguments of
 * the original {@code onMissileImpact} code.
 *
 * <p>All four are {@code new ItemMissile(MissileFormFactor.HUGE, MissileTier.TIER3)}, i.e. the
 * {@code HUGE} default fuel {@code KEROSENE_LOXY} and its 12,000 mB capacity, stack size 1 and
 * {@code missileTab}. The warhead columns are the literals of the original source:</p>
 *
 * <ul>
 *   <li>{@code EntityMissileBurst}: {@code explodeStandard(50F, 48, false)};</li>
 *   <li>{@code EntityMissileInferno}: {@code explodeStandard(50F, 48, true)} followed by
 *       {@code ExplosionChaos.igniteAllBlocks(..., 10)} and
 *       {@code ExplosionChaos.igniteFlammableBlocks(..., 25)};</li>
 *   <li>{@code EntityMissileRain}: {@code createExplosion(25F, true)} plus
 *       {@code ExplosionChaos.cluster(..., 100, yaw, pitch, PI/4, PI/4, 1F)} and the
 *       {@code isCluster} commit-on-descent flag;</li>
 *   <li>{@code EntityMissileDrill}: 30 {@code ExplosionNT(10F)} stages with
 *       {@code ExAttrib.ERRODE}, one per block downwards.</li>
 * </ul>
 *
 * <p>{@link #debris()} and {@link #rareDrop()} reproduce {@code EntityMissileTier3.getDebris()}
 * (16 steel plates, 10 titanium plates, one large thruster) and the per-missile rare drop of the
 * original classes. They are built on demand because the items do not exist yet while the enum
 * class is initialised.</p>
 */
public enum Missile3Type implements MissileProfile {
    /** {@code missile_burst} / {@code EntityMissileBurst}: {@code explodeStandard(50F, 48, false)}. */
    BURST("missile_burst", MissileType.Effect.STANDARD, 50F, 48, false, 0, 0, 0),
    /** {@code missile_inferno} / {@code EntityMissileInferno}: as burst, with fire and both igniters. */
    INFERNO("missile_inferno", MissileType.Effect.STANDARD, 50F, 48, true, 0, 10, 25),
    /** {@code missile_rain} / {@code EntityMissileRain}: 25F vanilla blast + 100 submunitions. */
    RAIN("missile_rain", MissileType.Effect.CLUSTER, 25F, 0, true, 100, 0, 0),
    /** {@code missile_drill} / {@code EntityMissileDrill}: 30 x 10F eroding explosions downwards. */
    DRILL("missile_drill", MissileType.Effect.DRILL, 10F, 0, false, 30, 0, 0);

    /** {@code MissileFuel.KEROSENE_LOXY.defaultCap}, the capacity every tier 3 missile carries. */
    public static final int FUEL_CAP = 12_000;

    private final String id;
    private final MissileType.Effect effect;
    private final float radius;
    private final int resolution;
    private final boolean fire;
    private final int count;
    private final int igniteAll;
    private final int igniteFlammable;

    Missile3Type(String id, MissileType.Effect effect, float radius, int resolution, boolean fire,
            int count, int igniteAll, int igniteFlammable) {
        this.id = id;
        this.effect = effect;
        this.radius = radius;
        this.resolution = resolution;
        this.fire = fire;
        this.count = count;
        this.igniteAll = igniteAll;
        this.igniteFlammable = igniteFlammable;
    }

    @Override public String id() { return this.id; }
    @Override public MissileTier tier() { return MissileTier.TIER3; }
    @Override public MissileFormFactor formFactor() { return MissileFormFactor.HUGE; }
    @Override public MissileFuel fuel() { return MissileFuel.KEROSENE_LOXY; }
    @Override public int fuelCap() { return FUEL_CAP; }
    @Override public boolean launchable() { return true; }
    @Override public MissileType.Effect effect() { return this.effect; }
    @Override public float radius() { return this.radius; }
    @Override public int resolution() { return this.resolution; }
    @Override public boolean fire() { return this.fire; }
    @Override public int count() { return this.count; }
    @Override public int igniteAll() { return this.igniteAll; }
    @Override public int igniteFlammable() { return this.igniteFlammable; }

    /** {@code EntityMissileTier3.getDebris()}: the same three stacks for every tier 3 missile. */
    @Override
    public List<ItemStack> debris() {
        return List.of(new ItemStack(HbmPort.PLATE_STEEL.get(), 16),
                new ItemStack(HbmPort.PLATE_TITANIUM.get(), 10),
                new ItemStack(Missile3Registration.THRUSTER_LARGE.get(), 1));
    }

    /** The original {@code getDebrisRareDrop()} of each tier 3 entity class. */
    @Override
    public ItemStack rareDrop() {
        return switch (this) {
            case BURST -> new ItemStack(Missile3Registration.WARHEAD_GENERIC_LARGE.get());
            case INFERNO -> new ItemStack(Missile3Registration.WARHEAD_INCENDIARY_LARGE.get());
            case RAIN -> new ItemStack(Missile3Registration.WARHEAD_CLUSTER_LARGE.get());
            case DRILL -> new ItemStack(Missile3Registration.WARHEAD_BUSTER_LARGE.get());
        };
    }
}
