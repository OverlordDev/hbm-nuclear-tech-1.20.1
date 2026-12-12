package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.blocks.machine.FoundrySlagtap}; the outlet that spills onto slag blocks. */
public class FoundrySlagtapBlock extends FoundryOutletBlock {
    public FoundrySlagtapBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FoundrySlagtapEntity(pos, state); }
}
