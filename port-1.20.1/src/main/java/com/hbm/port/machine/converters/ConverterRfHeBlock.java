package com.hbm.port.machine.converters;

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
 * Port of {@code com.hbm.blocks.machine.BlockConverterRfHe}: {@code Material.iron}, hardness 5,
 * resistance 10, the {@code machine_converter_rf_he} texture.
 */
public class ConverterRfHeBlock extends BaseEntityBlock {
    public ConverterRfHeBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConverterRfHeEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                ConverterRegistration.MACHINE_CONVERTER_RF_HE_ENTITY.get(), ConverterRfHeEntity::serverTick);
    }
}
