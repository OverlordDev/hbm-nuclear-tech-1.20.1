package com.hbm.port.block.barbwire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockSandbags extends Block {
    BlockSandbags() {
        super(Properties.of().strength(5, 30).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(PipeBlock.NORTH, false).setValue(PipeBlock.SOUTH, false)
                .setValue(PipeBlock.EAST, false).setValue(PipeBlock.WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PipeBlock.NORTH, PipeBlock.SOUTH, PipeBlock.EAST, PipeBlock.WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos other = context.getClickedPos().relative(side);
            state = updateShape(state, side, context.getLevel().getBlockState(other), context.getLevel(), context.getClickedPos(), other);
        }
        return state;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        if (side.getAxis().isVertical()) return state;
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), neighbor.is(this) || neighbor.isSolidRender(level, other));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return box(state.getValue(PipeBlock.WEST) ? 0 : 4, 0, state.getValue(PipeBlock.NORTH) ? 0 : 4,
                state.getValue(PipeBlock.EAST) ? 16 : 12, 16, state.getValue(PipeBlock.SOUTH) ? 16 : 12);
    }
}
