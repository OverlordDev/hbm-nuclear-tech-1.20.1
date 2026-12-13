package com.hbm.port.machine.fusion;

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
 * Port of {@code BlockFusionTorusStruct} / {@code TileEntityFusionTorusStruct}, the block that
 * turns a completed {@code fusion_component} shell into the assembled vessel.
 *
 * <p>The original checks every layout cell against the matching component metadata once every 20
 * ticks, skips its own cell and replaces itself with the torus controller at metadata 12 before
 * filling the space. The port performs the same scan and conversion in
 * {@link FusionTorusBlock#assembleFromComponents}.</p>
 */
public class FusionStructCoreBlock extends BaseEntityBlock {
    public FusionStructCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FusionStructCoreEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FusionRegistration.STRUCT_TORUS_CORE_ENTITY.get(), FusionStructCoreEntity::serverTick);
    }
}
