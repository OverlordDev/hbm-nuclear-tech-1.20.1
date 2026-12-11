package com.hbm.port.machine.ironfurnace;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class IronFurnaceItem extends BlockItem {
    public IronFurnaceItem(Block block, Properties properties) { super(block, properties); }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!IronFurnaceLayout.canPlace(context.getLevel(), context.getClickedPos(), facing)) return null;
        return context;
    }
}
