package com.hbm.port.block.steel;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class DecoBlock extends HorizontalDirectionalBlock implements ISpecialToolable {
    enum Kind { WALL, CORNER, ROOF, POLES }
    private final Kind kind;

    DecoBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, kind == Kind.POLES ? facing.getOpposite() : facing);
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER || (kind != Kind.WALL && kind != Kind.CORNER)) return false;
        BlockState state = level.getBlockState(pos);
        Direction dir = state.getValue(FACING);
        level.setBlockAndUpdate(pos, state.setValue(FACING, player.isShiftKeyDown() ? dir.getCounterClockWise() : dir.getClockWise()));
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (kind == Kind.ROOF) return box(0, 0, 0, 16, 1, 16);
        if (kind != Kind.WALL) return Shapes.block();
        return switch (state.getValue(FACING)) {
            case SOUTH -> box(0, 0, 0, 16, 16, 2);
            case WEST -> box(14, 0, 0, 16, 16, 16);
            case NORTH -> box(0, 0, 14, 16, 16, 16);
            default -> box(0, 0, 0, 2, 16, 16);
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (kind != Kind.CORNER) return getShape(state, level, pos, ctx);
        return switch (state.getValue(FACING)) {
            case SOUTH -> Shapes.or(box(0, 0, 0, 12, 16, 2), box(12, 0, 0, 16, 16, 4), box(14, 0, 4, 16, 16, 16));
            case WEST -> Shapes.or(box(14, 0, 0, 16, 16, 12), box(12, 0, 12, 16, 16, 16), box(0, 0, 14, 12, 16, 16));
            case NORTH -> Shapes.or(box(4, 0, 14, 16, 16, 16), box(0, 0, 12, 4, 16, 16), box(0, 0, 0, 2, 16, 12));
            default -> Shapes.or(box(0, 0, 4, 2, 16, 16), box(0, 0, 0, 4, 16, 4), box(4, 0, 0, 16, 16, 2));
        };
    }
}
