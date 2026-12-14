package com.hbm.port.block.deco2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

class PropBlock extends HorizontalDirectionalBlock {
    enum Kind { TOASTER, CRT, COMPUTER, CABINET }
    private final Kind kind;

    boolean isScreen() { return kind == Kind.CRT; }

    PropBlock(Kind kind) {
        super((kind == Kind.CABINET ? Properties.of().strength(10, 15) : Properties.of().strength(5, 10))
                .sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (kind == Kind.CRT) return Shapes.block();
        if (kind == Kind.TOASTER) return facing.getAxis() == Direction.Axis.Z
                ? box(4, 0, 6, 12, .325F * 16, 10) : box(6, 0, 4, 10, .325F * 16, 12);
        int inset = kind == Kind.COMPUTER ? 2 : 3;
        int height = kind == Kind.COMPUTER ? 14 : 16;
        int depth = kind == Kind.COMPUTER ? 10 : 12;
        return switch (facing) {
            case NORTH -> box(inset, 0, 16 - depth, 16 - inset, height, 16);
            case WEST -> box(16 - depth, 0, inset, 16, height, 16 - inset);
            case EAST -> box(0, 0, inset, depth, height, 16 - inset);
            default -> box(inset, 0, 0, 16 - inset, height, depth);
        };
    }
}
