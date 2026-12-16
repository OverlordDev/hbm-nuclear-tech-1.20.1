package com.hbm.port.client.items1;

import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * The {@code obj_tester} block item; identical behaviour to the generic block item, plus
 * the client renderer hook for the {@code ItemRenderLibrary} soyuz-module entry.
 */
public final class ObjTesterItem extends BlockItem {
    public ObjTesterItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }
}
