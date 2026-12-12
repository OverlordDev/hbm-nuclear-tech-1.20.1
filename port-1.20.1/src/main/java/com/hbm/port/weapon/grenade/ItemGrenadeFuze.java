package com.hbm.port.weapon.grenade;

import net.minecraft.world.item.Item;

/** Port of {@code ItemGrenadeFuze}: one item per fuze constant, original 64 stack size. */
public class ItemGrenadeFuze extends Item {
    private final GrenadeFuze fuze;

    public ItemGrenadeFuze(GrenadeFuze fuze) {
        super(new Item.Properties());
        this.fuze = fuze;
    }

    public GrenadeFuze fuze() { return fuze; }
}
