package com.hbm.port.block.steel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class SteelScaffoldBlock extends Block {
    // Upper two metadata bits in BlockScaffold. The low bits are separate colour IDs.
    static final IntegerProperty FRAME = IntegerProperty.create("frame", 0, 3);

    SteelScaffoldBlock(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRAME);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        int frame = switch (ctx.getClickedFace().getAxis()) {
            case Y -> ctx.getHorizontalDirection().getAxis() == Direction.Axis.Z ? 0 : 2;
            case Z -> 1;
            case X -> 3;
        };
        return defaultBlockState().setValue(FRAME, frame);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90
                ? state.setValue(FRAME, state.getValue(FRAME) ^ 2) : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FRAME)) {
            case 0 -> box(0, 0, 2, 16, 16, 14);
            case 2 -> box(2, 0, 0, 14, 16, 16);
            default -> box(0, 2, 0, 16, 14, 16);
        };
    }
}
