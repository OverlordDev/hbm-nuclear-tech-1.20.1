package com.hbm.port.weapon.grenade;

import net.minecraft.world.item.Item;

/** Port of {@code ItemGrenadeFilling}: one item per filling constant, original 64 stack size. */
public class ItemGrenadeFilling extends Item {
    private final GrenadeFilling filling;

    public ItemGrenadeFilling(GrenadeFilling filling) {
        super(new Item.Properties());
        this.filling = filling;
    }

    public GrenadeFilling filling() { return filling; }
}
