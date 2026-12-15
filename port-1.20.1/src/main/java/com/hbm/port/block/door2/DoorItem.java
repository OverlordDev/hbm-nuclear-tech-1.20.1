package com.hbm.port.block.door2;

import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class DoorItem extends BlockItem {
    public DoorItem(net.minecraft.world.level.block.Block block) {
        super(block, new Properties());
    }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(DoorRenderer.itemExtensions());
    }
}
