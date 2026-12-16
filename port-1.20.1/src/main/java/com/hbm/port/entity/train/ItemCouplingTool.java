package com.hbm.port.entity.train;

import net.minecraft.world.item.Item;

/** Port of {@code com.hbm.items.tool.ItemCouplingTool}: a plain stack-size-1 tool item with no behaviour of its own. */
public class ItemCouplingTool extends Item {
    public ItemCouplingTool() {
        super(new Item.Properties().stacksTo(1));
    }
}
