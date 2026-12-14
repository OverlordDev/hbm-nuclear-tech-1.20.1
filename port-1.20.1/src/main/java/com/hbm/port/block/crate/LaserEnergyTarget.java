package com.hbm.port.block.crate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Slice-local counterpart of {@code api.hbm.block.ILaserable}, which the port does not carry yet.
 * A laser emitter calls {@link #addEnergy} on the block entity (the tungsten crate is the only
 * target in this slice). Coordinates are the world position of the target block.
 */
public interface LaserEnergyTarget {
    void addEnergy(Level level, BlockPos pos, long energy, Direction dir);
}
