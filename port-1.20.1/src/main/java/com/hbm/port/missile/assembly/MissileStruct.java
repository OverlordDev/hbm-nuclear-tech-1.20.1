package com.hbm.port.missile.assembly;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.handler.MissileStruct}: the four or five parts read back from a custom
 * missile. The original byte-buffer form fed the multipart render packet; that packet and renderer
 * are not part of this slice, so only the item-side structure is kept.
 */
public class MissileStruct {
    public ItemCustomMissilePart warhead;
    public ItemCustomMissilePart fuselage;
    public ItemCustomMissilePart fins;
    public ItemCustomMissilePart thruster;

    public MissileStruct() { }

    public MissileStruct(ItemStack warhead, ItemStack fuselage, ItemStack fins, ItemStack thruster) {
        if (warhead != null && warhead.getItem() instanceof ItemCustomMissilePart part) this.warhead = part;
        if (fuselage != null && fuselage.getItem() instanceof ItemCustomMissilePart part) this.fuselage = part;
        if (fins != null && fins.getItem() instanceof ItemCustomMissilePart part) this.fins = part;
        if (thruster != null && thruster.getItem() instanceof ItemCustomMissilePart part) this.thruster = part;
    }

    public MissileStruct(Item warhead, Item fuselage, Item fins, Item thruster) {
        if (warhead instanceof ItemCustomMissilePart part) this.warhead = part;
        if (fuselage instanceof ItemCustomMissilePart part) this.fuselage = part;
        if (fins instanceof ItemCustomMissilePart part) this.fins = part;
        if (thruster instanceof ItemCustomMissilePart part) this.thruster = part;
    }
}
