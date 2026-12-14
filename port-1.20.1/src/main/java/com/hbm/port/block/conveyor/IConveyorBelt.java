package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code api.hbm.conveyor.IConveyorBelt}.
 *
 * <p>The original passed {@code (World, x, y, z, Vec3)} to every method; 1.20.1 takes the
 * {@link BlockPos} instead. The three methods keep their original meaning: {@code canItemStay}
 * decides whether the moving item is still supported, {@code getTravelLocation} returns the
 * position the item moves to this tick, and {@code getClosestSnappingPosition} returns the point
 * on the belt line the item is pulled towards.</p>
 */
public interface IConveyorBelt {
    /** Returns true if the item should stay on the conveyor, false if the item should drop off. */
    boolean canItemStay(BlockGetter level, BlockPos pos, Vec3 itemPos);

    Vec3 getTravelLocation(BlockGetter level, BlockPos pos, Vec3 itemPos, double speed);

    Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos);
}
