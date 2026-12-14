package com.hbm.port.block.barbwire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockChain extends Block {
    static final DirectionProperty FACING = DirectionProperty.create("facing", d -> d != Direction.UP);
    static final BooleanProperty END = BooleanProperty.create("end");

    BlockChain() {
        super(BarbwireRegistration.iron(0.25F, 2).noCollission());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN).setValue(END, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, END);
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int y = state.getValue(END) ? 4 : 0;
        return switch (state.getValue(FACING)) {
            case NORTH -> box(6, y, 14, 10, 16, 16);
            case SOUTH -> box(6, y, 0, 10, 16, 2);
            case WEST -> box(14, y, 6, 16, 16, 10);
            case EAST -> box(0, y, 6, 2, 16, 10);
            default -> box(6, y, 6, 10, 16, 10);
        };
    }

    private boolean supported(LevelReader level, BlockPos pos, Direction face) {
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    private boolean aligned(BlockState other, Direction face) {
        return other.is(this) && other.getValue(FACING) == face;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        return aligned(level.getBlockState(pos.above()), face) || supported(level, pos, face);
    }

    private BlockState withEnd(BlockState state, LevelReader level, BlockPos pos) {
        boolean continues = aligned(level.getBlockState(pos.below()), state.getValue(FACING)) || supported(level, pos, Direction.UP);
        return state.setValue(END, !continues);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return placement(context.getLevel(), context.getClickedPos(), context.getClickedFace());
    }

    BlockState placement(LevelReader level, BlockPos pos, Direction clicked) {
        BlockState above = level.getBlockState(pos.above());
        Direction face = null;
        if (clicked.getAxis().isHorizontal() && supported(level, pos, clicked)) face = clicked;
        else if (above.is(this)) face = above.getValue(FACING);
        else if (supported(level, pos, Direction.DOWN)) face = Direction.DOWN;
        else {
            // Legacy checks overwrite earlier matches in metadata order 2, 3, 4, 5.
            for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                if (supported(level, pos, side)) face = side;
            }
        }
        return face == null ? null : withEnd(defaultBlockState().setValue(FACING, face), level, pos);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        if (!canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
        return dir == Direction.DOWN ? withEnd(state, level, pos) : state;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
