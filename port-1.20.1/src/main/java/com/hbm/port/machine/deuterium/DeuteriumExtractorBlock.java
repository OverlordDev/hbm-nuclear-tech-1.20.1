package com.hbm.port.machine.deuterium;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.MachineDeuteriumExtractor}: a single-block machine with the
 * original {@code deuterium_extractor_side} sides and {@code deuterium_extractor_top_water} top and
 * bottom, hardness 5 and resistance 10.
 *
 * <p>The 1.7.10 block has no rotation, no GUI, no inventory and no look-overlay override beyond the
 * optional tooltip overlay, so none of those are added here.</p>
 */
public class DeuteriumExtractorBlock extends BaseEntityBlock {
    public DeuteriumExtractorBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeuteriumExtractorEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, DeuteriumRegistration.DEUTERIUM_EXTRACTOR_ENTITY.get(),
                        DeuteriumExtractorEntity::serverTick);
    }
}
