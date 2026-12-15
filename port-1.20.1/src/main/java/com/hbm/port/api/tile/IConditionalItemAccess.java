package com.hbm.port.api.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code IConditionalInvAccess}: per-cell sided inventory access. Where 1.20's
 * {@code WorldlyContainer} only receives the face, the original machines answered per port cell
 * ({@code getAccessibleSlotsFromSide(x, y, z, side)} with the interacting cell known), so the
 * same machine exposes different slots on different port cells of the same face.
 *
 * <p>{@link #getSlotsForFace(Direction)} keeps returning the union for vanilla hoppers; this
 * interface is the faithful per-cell API on top of it.</p>
 */
public interface IConditionalItemAccess {
    /** The slots accessible from the given interacting cell through the given face. */
    int[] getAccessibleSlotsFromSide(BlockPos from, Direction side);

    /** {@code canInsertItem(x, y, z, slot, stack, side)}, gated on the per-cell slot set. */
    default boolean canInsertItem(BlockPos from, int slot, ItemStack stack, Direction side) {
        for (int accessible : getAccessibleSlotsFromSide(from, side)) if (accessible == slot) return true;
        return false;
    }

    /** {@code canExtractItem(x, y, z, slot, stack, side)}, gated on the per-cell slot set. */
    default boolean canExtractItem(BlockPos from, int slot, ItemStack stack, Direction side) {
        for (int accessible : getAccessibleSlotsFromSide(from, side)) if (accessible == slot) return true;
        return false;
    }
}
