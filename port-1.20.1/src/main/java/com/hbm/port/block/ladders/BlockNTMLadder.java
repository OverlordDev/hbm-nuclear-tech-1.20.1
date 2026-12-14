package com.hbm.port.block.ladders;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BlockNTMLadder extends LadderBlock {
    private static final Direction[] ORDER = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final VoxelShape NORTH = box(0, 0, 14, 16, 16, 16);
    private static final VoxelShape SOUTH = box(0, 0, 0, 16, 16, 2);
    private static final VoxelShape WEST = box(14, 0, 0, 16, 16, 16);
    private static final VoxelShape EAST = box(0, 0, 0, 2, 16, 16);

    BlockNTMLadder() {
        super(Properties.of().strength(0.25F, 2).sound(SoundType.STONE).noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> EAST;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
        Direction face = context.getClickedFace();
        if (face.getAxis().isHorizontal() && state.setValue(FACING, face).canSurvive(context.getLevel(), pos)) {
            return state.setValue(FACING, face);
        }
        for (Direction direction : ORDER) {
            BlockState candidate = state.setValue(FACING, direction);
            if (candidate.canSurvive(context.getLevel(), pos)) return candidate;
        }
        return null;
    }
}
