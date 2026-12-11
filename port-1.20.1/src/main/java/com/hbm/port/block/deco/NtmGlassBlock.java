package com.hbm.port.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of com.hbm.blocks.generic.BlockNTMGlassCT minus the 1.7.10 connected-texture renderer:
 * a see-through full block that keeps the original light opacity of 0 and drops itself only
 * when harvested with silk touch (the original {@code quantityDropped} returned 0 and
 * {@code canSilkHarvest} returned true). The cutout/translucent render pass is selected by the
 * model's {@code render_type}.
 */
public class NtmGlassBlock extends Block {
    public NtmGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** The original setLightOpacity(0). */
    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }
}
