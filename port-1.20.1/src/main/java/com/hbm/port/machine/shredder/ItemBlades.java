package com.hbm.port.machine.shredder;

import net.minecraft.world.item.Item;

/**
 * Port of {@code com.hbm.items.machine.ItemBlades}: a plain item whose only property is its
 * durability. The original also forced a max stack of 1 in {@code ModItems}; the registration
 * passes {@code stacksTo(1)} to keep that.
 */
public class ItemBlades extends Item {
    public ItemBlades(Properties properties, int durability) {
        super(properties.durability(durability));
    }
}
