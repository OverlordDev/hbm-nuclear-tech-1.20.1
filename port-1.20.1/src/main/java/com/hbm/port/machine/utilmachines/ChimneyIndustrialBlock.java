package com.hbm.port.machine.utilmachines;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** {@code ModBlocks.chimney_industrial}: Material.iron, hardness 5, resistance 100, {@code concrete_colored_ext.machine}. */
public class ChimneyIndustrialBlock extends ChimneyBlock {
    public ChimneyIndustrialBlock(Properties properties) {
        super(properties, ChimneyLayout.INDUSTRIAL, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_PART);
    }

    @Override @Nullable protected BlockEntity createCore(BlockPos pos, BlockState state) {
        return new ChimneyIndustrialEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_ENTITY.get(), ChimneyEntity::serverTick);
    }
}
