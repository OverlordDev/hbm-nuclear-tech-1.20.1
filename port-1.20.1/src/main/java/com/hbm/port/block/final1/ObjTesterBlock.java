package com.hbm.port.block.final1;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Port of {@code TestObjTester}: a non-opaque full cube whose {@code FACING} follows the
 * original placement metadata ({@code floor(yaw * 4 / 360 + 0.5) & 3} mapped to meta
 * 5, 3, 4, 2 = east, south, west, north). The original dropship OBJ renderer is not ported;
 * the block renders its {@code test_render} cube instead.
 */
public class ObjTesterBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final Direction[] META = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    public ObjTesterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getPlayer() == null) return defaultBlockState();
        int i = (int) Math.floor(context.getPlayer().getYRot() * 4.0F / 360.0F + 0.5D) & 3;
        return defaultBlockState().setValue(FACING, META[i]);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ObjTesterBlockEntity(pos, state);
    }
}
