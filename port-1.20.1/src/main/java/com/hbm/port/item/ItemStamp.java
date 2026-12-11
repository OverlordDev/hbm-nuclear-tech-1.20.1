package com.hbm.port.item;

import net.minecraft.world.item.Item;

/** Port of com.hbm.items.machine.ItemStamp; stamps are single-use-limited pressing tools. */
public class ItemStamp extends Item {
    public enum StampType {
        FLAT,
        PLATE,
        WIRE,
        CIRCUIT,
        C357,
        C44,
        C50,
        C9,
        PRINTING1,
        PRINTING2,
        PRINTING3,
        PRINTING4,
        PRINTING5,
        PRINTING6,
        PRINTING7,
        PRINTING8
    }

    private final StampType type;

    public ItemStamp(Properties properties, StampType type) {
        super(properties);
        this.type = type;
    }

    public StampType stampType() {
        return type;
    }
}
