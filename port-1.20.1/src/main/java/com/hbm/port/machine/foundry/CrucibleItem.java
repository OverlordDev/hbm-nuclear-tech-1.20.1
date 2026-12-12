package com.hbm.port.machine.foundry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

/** Places the crucible core first and lets {@link CrucibleBlock#place} build the 3 x 3 x 2 shell. */
public class CrucibleItem extends BlockItem {
    public CrucibleItem(Block block, Properties properties) { super(block, properties); }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        BlockPos core = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (!CrucibleLayout.canPlace(context.getLevel(), core)) return null;
        return BlockPlaceContext.at(context, core, context.getClickedFace());
    }
}
