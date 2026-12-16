package com.hbm.port.client.tesr;

import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Block item with the render2 client hook: identical behaviour to the generic block item,
 * plus the BEWLR attachment for items in {@link Render2ItemSpecs} (the {@code ObjTesterItem}
 * pattern). Items without a spec keep their baked model untouched.
 */
public class Render2BlockItem extends BlockItem {
    public Render2BlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) Render2Items.attach(this, consumer);
    }
}
