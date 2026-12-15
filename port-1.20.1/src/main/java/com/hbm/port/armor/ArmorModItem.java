package com.hbm.port.armor;

import net.minecraft.world.item.Item;

/**
 * Port of {@code com.hbm.items.armor.ItemArmorMod}: a stack-to-one mod item with a fixed mod slot
 * and the armor types it applies to. The original tooltip lines are not reproduced.
 */
public class ArmorModItem extends Item {
    public final int type;
    public final boolean helmet;
    public final boolean chestplate;
    public final boolean leggings;
    public final boolean boots;

    public ArmorModItem(int type, boolean helmet, boolean chestplate, boolean leggings, boolean boots) {
        super(new Item.Properties().stacksTo(1));
        this.type = type;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
    }
}
