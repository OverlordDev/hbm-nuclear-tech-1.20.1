package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.blocks.network.CraneUnboxer} (the original "Conveyor Unboxer"). */
public class CraneUnboxerBlock extends CraneBlock {
    public CraneUnboxerBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneUnboxerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_UNBOXER_ENTITY.get(), CraneBlockEntity::tick);
    }
}
