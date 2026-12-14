package com.hbm.port.block.steel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class MetalFenceBlock extends FenceBlock {
    MetalFenceBlock(Properties properties) { super(properties); }

    @Override
    public boolean connectsTo(BlockState other, boolean sturdy, Direction side) {
        return other.getBlock() instanceof MetalFenceBlock || other.getBlock() instanceof FenceGateBlock
                || (sturdy && other.canOcclude() && other.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
                BlockPos.ZERO) && !other.is(Blocks.BARRIER));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return box(state.getValue(WEST) ? 0 : 6, 0, state.getValue(NORTH) ? 0 : 6,
                state.getValue(EAST) ? 16 : 10, 16, state.getValue(SOUTH) ? 16 : 10);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.or(box(6, 0, state.getValue(NORTH) ? 0 : 6, 10, 16, state.getValue(SOUTH) ? 16 : 10),
                box(state.getValue(WEST) ? 0 : 6, 0, 6, state.getValue(EAST) ? 16 : 10, 16, 10));
    }
}
