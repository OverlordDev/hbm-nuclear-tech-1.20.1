package com.hbm.port.block.cm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockCMGlass}, used only by {@code ModBlocks.cm_tank} (EnumCMMaterials).
 *
 * <p>The original overrides {@code isOpaqueCube()} and {@code renderAsNormalBlock()} to false and
 * {@code shouldSideBeRendered} to hide a face only when the neighbour is the same block instance,
 * which for the four metadata values means any other cm_tank variant. Collision and outline stay
 * the full cube. There is no tile entity, no fluid tank and no light emission.</p>
 */
public class CmTankBlock extends Block {
    public CmTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.getBlock() instanceof CmTankBlock || super.skipRendering(state, adjacentState, side);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }
}
