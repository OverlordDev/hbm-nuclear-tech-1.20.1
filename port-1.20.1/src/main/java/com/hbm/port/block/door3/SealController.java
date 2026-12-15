package com.hbm.port.block.door3;

import com.hbm.port.block.bomb.BombBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

final class SealController extends Block implements BombBlock {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    SealController() {
        super(Properties.of().strength(10, 100));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    static int radius(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Door3Registration.CONTROL.get())) return 0;
        sizes: for (int r = 1; r < 7; r++) {
            BlockPos center = pos.relative(state.getValue(FACING), -r);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos edge = center.relative(side, r);
                for (int i = -r; i < r; i++) {
                    BlockState part = level.getBlockState(edge.relative(side.getClockWise(), i));
                    if (!part.is(Door3Registration.FRAME.get()) && !part.is(Door3Registration.CONTROL.get())) continue sizes;
                }
            }
            return r;
        }
        return 0;
    }

    @Override public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        int r = radius(level, pos);
        if (r == 0) return BombReturnCode.ERROR_INCOMPATIBLE;
        BlockPos center = pos.relative(level.getBlockState(pos).getValue(FACING), -r);
        Iterable<BlockPos> inside = BlockPos.betweenClosed(center.offset(1-r, 0, 1-r), center.offset(r-1, 0, r-1));
        boolean closed = false;
        for (BlockPos p : inside) {
            if (level.getBlockState(p).is(Door3Registration.HATCH.get())) {
                closed = true;
                level.removeBlock(p, false);
            }
        }
        if (!closed) for (BlockPos p : inside) {
            if (!level.getBlockState(p).is(Blocks.AIR)) continue;
            level.setBlockAndUpdate(p, Door3Registration.HATCH.get().defaultBlockState());
            if (level.getBlockEntity(p) instanceof SealHatch.Cell cell) cell.bind(pos);
        }
        return BombReturnCode.TRIGGERED;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        explode(level, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level.isClientSide) return;
        boolean high = level.hasNeighborSignal(pos);
        if (high == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, high), UPDATE_CLIENTS);
        if (high) explode(level, pos);
    }
}
