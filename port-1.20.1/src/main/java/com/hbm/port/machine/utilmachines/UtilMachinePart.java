package com.hbm.port.machine.utilmachines;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Invisible shell block of a ported {@code BlockDummyable} multiblock: knows which core it belongs
 * to from its own block state, exactly like the original dummy metadata.
 */
public interface UtilMachinePart {
    /** The core position this shell belongs to. */
    BlockPos coreOf(BlockPos pos, BlockState state);
}
