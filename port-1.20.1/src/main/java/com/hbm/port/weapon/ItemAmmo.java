package com.hbm.port.weapon;

import net.minecraft.world.item.Item;

/**
 * One ammunition item of the Sedna families. The original {@code ammo_standard}, {@code ammo_shell}
 * and {@code ammo_secret} were metadata items; the port splits them into one plain item per
 * {@link EnumAmmo} constant, keeping the original stack size and the original per-entry
 * names/textures.
 */
public class ItemAmmo extends Item {
    private final EnumAmmo type;

    public ItemAmmo(EnumAmmo type) {
        super(new Item.Properties().stacksTo(type.maxStack()));
        this.type = type;
    }

    public EnumAmmo getAmmoType() { return type; }
}
