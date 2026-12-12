package com.hbm.port.weapon;

import net.minecraft.world.item.Item;

/**
 * One ammunition item of the black-powder family. The original {@code ammo_standard} was a single
 * metadata item; the port splits it into one plain item per {@link EnumAmmo} constant, keeping the
 * original 64 stack size and the original per-entry names/textures.
 */
public class ItemAmmo extends Item {
    private final EnumAmmo type;

    public ItemAmmo(EnumAmmo type) {
        super(new Item.Properties());
        this.type = type;
    }

    public EnumAmmo getAmmoType() { return type; }
}
