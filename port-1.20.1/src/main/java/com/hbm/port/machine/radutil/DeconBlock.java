package com.hbm.port.machine.radutil;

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
 * Port of {@code com.hbm.blocks.machine.BlockDecon}: a plain iron block with the original
 * {@code decon_side} sides and {@code decon_top} top. Hardness 5, resistance 10. The original has
 * no facing, GUI, redstone or container; the block entity only decontaminates entities in its
 * 2 x 2 x 2 box.
 */
public class DeconBlock extends BaseEntityBlock {
    public DeconBlock(Properties properties) {
        super(properties);
    }

    /** The original {@code tile.decon.name} key. */
    @Override public String getDescriptionId() { return "tile.decon.name"; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DeconEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, RadUtilRegistration.DECON_ENTITY.get(), DeconEntity::serverTick);
    }
}
