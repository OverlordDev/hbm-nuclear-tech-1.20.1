package com.hbm.port.client.tesr;

import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Block item with the tesr4 client hook: identical behaviour to the generic block item, plus
 * the BEWLR attachment for items in {@link Render4ItemSpecs} (the {@code Render3BlockItem}
 * pattern). Items without a spec keep their baked model untouched.
 */
public class Render4BlockItem extends BlockItem {
    public Render4BlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) Render4Items.attach(this, consumer);
    }
}
