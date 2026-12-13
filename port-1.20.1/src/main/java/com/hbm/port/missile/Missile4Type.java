package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.MissileItem.MissileFormFactor;
import com.hbm.port.missile.MissileItem.MissileFuel;
import com.hbm.port.missile.MissileItem.MissileTier;
import com.hbm.port.nuke.NukeConfig;
import com.hbm.port.nuke.NukeRegistration;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * The tier 4 missiles of {@code ModItems} and {@code EntityMissileTier4}, one row each, with the
 * original item metadata and the exact arguments of the original {@code onMissileImpact} code.
 *
 * <p>All four are {@code new ItemMissile(MissileFormFactor.ATLAS, MissileTier.TIER4)} in the
 * original 1.7.10 source, i.e. the {@code ATLAS} default fuel {@code JETFUEL_LOXY} and its
 * 16,000 mB capacity, stack size 1 and {@code missileTab}. (The slice brief said "HUGE"; the
 * original rows say {@code ATLAS}, and the port transfers the source.) The warhead columns are
 * the original literals:</p>
 *
 * <ul>
 *   <li>{@code EntityMissileNuclear}: {@code statFac(BombConfig.missileRadius)} plus the standard
 *       torex;</li>
 *   <li>{@code EntityMissileMirv}: {@code statFac(BombConfig.missileRadius * 2)} plus the standard
 *       torex. The original MIRV is not a cluster weapon despite the name - it is a single blast
 *       with twice the radius of the plain nuclear missile;</li>
 *   <li>{@code EntityMissileVolcano}: {@code ExplosionLarge.explode(..., 10F, true, true, true)}
 *       and a 3 x 3 x 3 volcanic lava cube with the volcano core in the middle;</li>
 *   <li>{@code EntityMissileDoomsday}: {@code statFac(BombConfig.missileRadius).moreFallout(100)}.</li>
 * </ul>
 *
 * <p>{@link #id()} is the original {@code setUnlocalizedName} and therefore the registry path.
 * The thermonuclear row keeps the original {@code missile_nuclear_cluster} id; the alias item
 * {@code missile_mirv} required by the slice brief is registered next to it with the same profile
 * and the same texture. {@code missile_doomsday} is launchable in the original, unlike the damaged
 * {@code missile_doomsday_rusted} which stays the inert item of the tier 3 stage.</p>
 */
public enum Missile4Type implements MissileProfile {
    /** {@code missile_nuclear}: {@code statFac(100)}, i.e. strength 200 / length 100. */
    NUCLEAR("missile_nuclear", MissileType.Effect.NUKE, NukeConfig.MISSILE_RADIUS, 0),
    /** {@code missile_nuclear_cluster}: {@code statFac(100 * 2)}, i.e. strength 400 / length 200. */
    MIRV("missile_nuclear_cluster", MissileType.Effect.MIRV, NukeConfig.MISSILE_RADIUS * 2, 0),
    /** {@code missile_volcano}: 10F explosion, lava cube and volcano core. */
    VOLCANO("missile_volcano", MissileType.Effect.VOLCANO, 10F, 0),
    /** {@code missile_doomsday}: {@code statFac(100).moreFallout(100)}. */
    DOOMSDAY("missile_doomsday", MissileType.Effect.NUKE, NukeConfig.MISSILE_RADIUS, NukeConfig.DOOMSDAY_FALLOUT_ADD);

    /** The alias registry path of {@link #MIRV}, required by the port brief next to the original id. */
    public static final String MIRV_ALIAS = "missile_mirv";

    private final String id;
    private final MissileType.Effect effect;
    private final float radius;
    private final int falloutAdd;

    Missile4Type(String id, MissileType.Effect effect, float radius, int falloutAdd) {
        this.id = id;
        this.effect = effect;
        this.radius = radius;
        this.falloutAdd = falloutAdd;
    }

    @Override public String id() { return this.id; }
    @Override public MissileTier tier() { return MissileTier.TIER4; }
    @Override public MissileFormFactor formFactor() { return MissileFormFactor.ATLAS; }
    @Override public MissileFuel fuel() { return MissileFuel.JETFUEL_LOXY; }
    @Override public int fuelCap() { return MissileFuel.JETFUEL_LOXY.defaultCap; }
    @Override public boolean launchable() { return true; }
    @Override public MissileType.Effect effect() { return this.effect; }
    @Override public float radius() { return this.radius; }
    @Override public int resolution() { return 0; }
    @Override public boolean fire() { return this.effect == MissileType.Effect.VOLCANO; }
    @Override public int count() { return 0; }
    @Override public int falloutAdd() { return this.falloutAdd; }

    /** {@code EntityMissileTier4.getDebris()}: 16 titanium, 20 steel, 12 aluminium, one large thruster. */
    @Override
    public List<ItemStack> debris() {
        if (this == DOOMSDAY) return List.of();
        return List.of(new ItemStack(HbmPort.PLATE_TITANIUM.get(), 16),
                new ItemStack(HbmPort.PLATE_STEEL.get(), 20),
                new ItemStack(HbmPort.PLATE_ALUMINIUM.get(), 12),
                new ItemStack(Missile3Registration.THRUSTER_LARGE.get(), 1));
    }

    /** The original {@code getDebrisRareDrop()} of each tier 4 entity class. */
    @Override
    public ItemStack rareDrop() {
        return switch (this) {
            case NUCLEAR -> new ItemStack(NukeRegistration.warheadNuclear());
            case MIRV -> new ItemStack(NukeRegistration.warheadMirv());
            case VOLCANO -> new ItemStack(NukeRegistration.warheadVolcano());
            case DOOMSDAY -> ItemStack.EMPTY;
        };
    }
}
