package com.hbm.port.weapon.grenade;

import net.minecraft.world.item.Item;

/** Port of {@code ItemGrenadeExtra}: one item per extra constant, original 64 stack size. */
public class ItemGrenadeExtra extends Item {
    private final GrenadeExtra extra;

    public ItemGrenadeExtra(GrenadeExtra extra) {
        super(new Item.Properties());
        this.extra = extra;
    }

    public GrenadeExtra extra() { return extra; }
}
