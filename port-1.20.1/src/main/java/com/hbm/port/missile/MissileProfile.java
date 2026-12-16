package com.hbm.port.missile;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * One row of the original missile catalogue, as far as the flight and the warhead are concerned:
 * the {@code ItemMissile} metadata (tier, form factor, fuel, capacity, launchability) plus the
 * {@code EntityMissileBaseNT} warhead values of the matching entity class.
 *
 * <p>Two enums implement this: {@link MissileType} for the tier 0..2 missiles that the first
 * missile stage already shipped, and {@link Missile3Type} for the tier 3 large conventional
 * missiles of this stage. Keeping the two tables apart means the tier 0..2 enum, its ordinals and
 * the existing contract tests stay exactly as they were; the entity addresses a row through
 * {@link MissileProfiles#indexOf} so one entity type and one NBT key cover both tables.</p>
 */
public interface MissileProfile {
    /** Original {@code setUnlocalizedName} id, i.e. the registry path. */
    String id();

    MissileItem.MissileTier tier();

    MissileItem.MissileFormFactor formFactor();

    MissileItem.MissileFuel fuel();

    /** Original {@code ItemMissile.fuelCap}; the fuel's default capacity unless overridden. */
    int fuelCap();

    /** Original {@code ItemMissile.launchable}. */
    boolean launchable();

    /** The original {@code onMissileImpact} dispatch kind. */
    MissileType.Effect effect();

    /** Original explosion {@code strength} argument. */
    float radius();

    /** Original {@code BlockAllocatorStandard} resolution, 0 where vanilla allocation is used. */
    int resolution();

    /** Original fire flag ({@code BlockMutatorFire} or the vanilla explosion fire flag). */
    boolean fire();

    /** Buster/erosion stage count or cluster submunition count. */
    int count();

    default boolean isCluster() { return this.effect() == MissileType.Effect.CLUSTER; }

    /** {@code ExplosionChaos.igniteAllBlocks} bound applied after the impact, 0 when unused. */
    default int igniteAll() { return 0; }

    /** {@code ExplosionChaos.igniteFlammableBlocks} bound applied after the impact, 0 when unused. */
    default int igniteFlammable() { return 0; }

    /** Original {@code getDebris()}, empty where the original kept no debris list. */
    default List<ItemStack> debris() { return List.of(); }

    /** Original {@code getDebrisRareDrop()}. */
    default ItemStack rareDrop() { return ItemStack.EMPTY; }

    /** {@code EntityMissileStealth.canBeSeenBy(radar)}: false for stealth coating. */
    default boolean stealth() { return false; }

    /**
     * {@code moreFallout(n)} units added to the fallout radius of the MK5 explosion, 0 when the
     * warhead does not call it. Only the tier 4 doomsday warhead uses the original value 100.
     */
    default int falloutAdd() { return 0; }
}
