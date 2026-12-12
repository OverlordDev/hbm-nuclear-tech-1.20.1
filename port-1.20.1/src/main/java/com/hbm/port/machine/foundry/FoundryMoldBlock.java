package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Port of {@code com.hbm.blocks.machine.FoundryMold}; the shallow 8/16 basin. */
public class FoundryMoldBlock extends FoundryCastingBlock {
    private static final VoxelShape SHAPE = box(0.5D);

    public FoundryMoldBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FoundryMoldEntity(pos, state); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}
