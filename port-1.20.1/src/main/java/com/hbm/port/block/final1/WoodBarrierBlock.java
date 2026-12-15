package com.hbm.port.block.final1;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code BlockBarrier}: 2px panels on every side whose neighbour is an opaque or
 * normal cube, plus the stored facing panel (placed flush against the clicked face, or from
 * the original yaw table on top/bottom placement), plus a top frame below an opaque block.
 * Collision is the full 2px panel per active side ({@code addCollisionBoxesToList}); the
 * post-and-rails look lives in the multipart models. Link properties mirror the neighbour
 * rule (modern {@code isFaceSturdy} for opaque/normal cube) and update on neighbour changes.
 */
public class WoodBarrierBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    private static final BooleanProperty[] LINKS = {null, UP, NORTH, SOUTH, WEST, EAST};
    private static final Direction[] YAW_META = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    public WoodBarrierBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
                .setValue(UP, false).setValue(NORTH, false).setValue(SOUTH, false).setValue(WEST, false).setValue(EAST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, NORTH, SOUTH, WEST, EAST);
    }

    private static boolean sturdy(BlockState neighbor, net.minecraft.world.level.LevelReader level, BlockPos pos, Direction side) {
        return neighbor.isFaceSturdy(level, pos, side.getOpposite());
    }

    private BlockState link(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos) {
        if (side == Direction.DOWN) return state;
        return state.setValue(LINKS[side.ordinal()], sturdy(neighbor, level, pos.relative(side), side));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing;
        if (face.getAxis().isHorizontal()) {
            facing = face;
        } else if (context.getPlayer() != null) {
            int i = (int) Math.floor(context.getPlayer().getYRot() * 4.0F / 360.0F + 0.5D) & 3;
            facing = YAW_META[i];
        } else {
            facing = Direction.NORTH;
        }
        BlockState state = defaultBlockState().setValue(FACING, facing);
        BlockPos pos = context.getClickedPos().relative(face);
        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN) state = link(state, side, context.getLevel().getBlockState(pos.relative(side)), context.getLevel(), pos);
        }
        return state;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        return link(state, side, neighbor, level, pos);
    }

    private VoxelShape panel(Direction side) {
        return switch (side) {
            case NORTH -> box(0, 0, 0, 16, 16, 2);
            case SOUTH -> box(0, 0, 14, 16, 16, 16);
            case WEST -> box(0, 0, 0, 2, 16, 16);
            case EAST -> box(14, 0, 0, 16, 16, 16);
            default -> Shapes.empty();
        };
    }

    private boolean active(BlockState state, Direction side) {
        return state.getValue(LINKS[side.ordinal()]) || state.getValue(FACING) == side.getOpposite();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return collision(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return collision(state);
    }

    private VoxelShape collision(BlockState state) {
        VoxelShape shape = Shapes.empty();
        for (Direction side : List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
            if (active(state, side)) shape = Shapes.or(shape, panel(side));
        }
        return shape;
    }

    static int yawIndex(float yaw) {
        return Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
    }
}
