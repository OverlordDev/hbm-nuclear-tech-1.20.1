package com.hbm.port.machine.deuterium;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Port of {@code com.hbm.blocks.machine.MachinePuF6Tank}: hardness 5, resistance 10, the original
 * {@code machine_puf6_tank} texture and the four horizontal rotations of the 1.7.10 block metadata.
 *
 * <p>In this source the block entity is literally {@code public class
 * TileEntityMachinePuF6Tank extends TileEntity { }}, so there is no tank, no capacity, no port, no
 * GUI and no inventory to port. The block is the decorative plutonium hexafluoride tank model
 * ({@code tank.obj} + {@code PUF6Tank.png}) used by dungeons and the starter kit. The original
 * {@code getItemDropped} returns {@code null}; the port therefore gives the block no loot table.</p>
 */
public class PuF6TankBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public PuF6TankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PuF6TankEntity(pos, state);
    }
}
