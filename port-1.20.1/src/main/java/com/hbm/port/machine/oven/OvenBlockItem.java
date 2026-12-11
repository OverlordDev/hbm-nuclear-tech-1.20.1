package com.hbm.port.machine.oven;

import com.hbm.port.machine.firebox.FireboxLayout;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

/** Placement item of the 3 x 3 x 1 heater oven and ash pit; the clicked block becomes the front part. */
public class OvenBlockItem extends BlockItem {
    public OvenBlockItem(Block block, Properties properties) { super(block, properties); }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = FireboxLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!FireboxLayout.canPlace(context.getLevel(), core)) return null;
        return BlockPlaceContext.at(context, core, context.getClickedFace());
    }
}
