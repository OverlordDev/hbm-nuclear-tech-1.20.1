package com.hbm.port.block.cm;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockCMPort}: a {@code BlockCM}/{@code BlockCMPort} variant with a tile entity.
 * {@code createNewTileEntity} always returns {@code new TileEntityProxyCombo().inventory().power().fluid()};
 * {@code onBlockAdded} only calls super and {@code breakBlock} removes the tile entity.
 */
public class CmPortBlock extends BaseEntityBlock {
    public CmPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CmPortEntity(pos, state);
    }
}
