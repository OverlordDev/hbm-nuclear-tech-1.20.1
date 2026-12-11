package com.hbm.port.machine;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class BlastFurnaceItem extends BlockItem {
    public BlastFurnaceItem(Block block, Properties properties) { super(block, properties); }
    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        BlockPos anchor = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = BlastFurnaceLayout.coreFromAnchor(anchor, facing);
        if (!BlastFurnaceLayout.canPlace(context.getLevel(), core, anchor)) return null;
        return BlockPlaceContext.at(context, core, context.getClickedFace());
    }
}
