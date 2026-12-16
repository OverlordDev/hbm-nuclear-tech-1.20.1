package com.hbm.port.api.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.tileentity.IOverpressurable}: a fluid receiver that reacts to the
 * RBMK meltdown pipe-overpressure event with its own explosion logic instead of being deleted
 * and blown up generically (see {@code RbmkOverpressure}).
 */
public interface IOverpressurable {
    /** Original {@code explode(World world, int x, int y, int z)}. */
    void explode(Level world, BlockPos pos);
}
