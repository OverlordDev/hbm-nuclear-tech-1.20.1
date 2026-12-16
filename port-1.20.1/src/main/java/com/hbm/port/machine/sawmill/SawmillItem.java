package com.hbm.port.machine.sawmill;

import com.hbm.port.client.tesr.Render3BlockItem;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class SawmillItem extends Render3BlockItem {
    public SawmillItem(Block block, Properties properties) { super(block, properties); }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = SawmillLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!SawmillLayout.canPlace(context.getLevel(), core)) return null;
        return BlockPlaceContext.at(context, core, context.getClickedFace());
    }
}
