package com.hbm.port.machine.press;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Checks the full three block volume before the core is placed, like BlockDummyable.checkRequirement. */
public class PressItem extends BlockItem {
    public PressItem(Block block, Properties properties) { super(block, properties); }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) com.hbm.port.client.tesr.Render3Items.attach(this, consumer);
    }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        BlockPos core = context.getClickedPos();
        Level level = context.getLevel();
        return PressBlock.canPlace(level, core) ? context : null;
    }
}
