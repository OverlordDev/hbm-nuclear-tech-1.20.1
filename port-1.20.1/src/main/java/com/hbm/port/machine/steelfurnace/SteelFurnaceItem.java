package com.hbm.port.machine.steelfurnace;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class SteelFurnaceItem extends BlockItem {
    public SteelFurnaceItem(Block block, Properties properties) { super(block, properties); }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = SteelFurnaceLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!SteelFurnaceLayout.canPlace(context.getLevel(), core)) return null;
        return BlockPlaceContext.at(context, core, context.getClickedFace());
    }
}
