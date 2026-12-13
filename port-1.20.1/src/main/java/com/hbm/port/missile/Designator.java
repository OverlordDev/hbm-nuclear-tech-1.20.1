package com.hbm.port.missile;

import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code api.hbm.item.IDesignatorItem} restricted to what the ported designators need: a
 * readiness flag and the target X/Z pair.
 *
 * <p>The original signature was {@code isReady(World, ItemStack, int x, int y, int z)} and
 * {@code getCoords(World, ItemStack, int x, int y, int z)}; none of the three original designator
 * implementations used the pad coordinates, they only read the {@code xCoord}/{@code zCoord} NBT
 * integers of the stack. The port keeps exactly that.</p>
 */
public interface Designator {
    /** Original {@code isReady}: a stack with a target tag is ready. */
    boolean isReady(ItemStack stack);

    /** Original {@code getCoords().xCoord}, floored to a block coordinate. */
    int targetX(ItemStack stack);

    /** Original {@code getCoords().zCoord}, floored to a block coordinate. */
    int targetZ(ItemStack stack);
}
