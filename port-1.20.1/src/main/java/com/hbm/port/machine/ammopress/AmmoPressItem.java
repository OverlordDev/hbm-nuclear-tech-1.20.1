package com.hbm.port.machine.ammopress;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Checks the original 3 x 2 x 1 volume before the core is placed, like {@code BlockDummyable.checkRequirement}. */
public class AmmoPressItem extends BlockItem {
    public AmmoPressItem(Block block, Properties properties) { super(block, properties); }

    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            com.hbm.port.client.tesr.Render2Items.attach(this, consumer);
        }
    }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        BlockPos core = context.getClickedPos();
        Level level = context.getLevel();
        boolean alongZ = context.getHorizontalDirection().getAxis() == Direction.Axis.X;
        return AmmoPressBlock.canPlace(level, core, alongZ) ? context : null;
    }
}
