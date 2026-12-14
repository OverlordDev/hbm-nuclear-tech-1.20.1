package com.hbm.port.material.armor.mask;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import java.util.Set;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * A non-filterable mask helmet ({@code asbestos_helmet}, {@code mask_rag}, {@code mask_piss}):
 * plain armor stats with the {@code ArmorRegistry} hazards it carries on its own. Radiation
 * resistance stays zero, exactly as in {@code HazmatRegistry} (no entry for any of the three).
 */
public class PlainMaskItem extends HbmArmorItem {
    private final Set<HazardClass> hazards;

    public PlainMaskItem(HbmArmorMaterial material, String texture, Set<HazardClass> hazards) {
        super(material, ArmorItem.Type.HELMET, texture, ArmorAbilities.NONE, new Item.Properties().stacksTo(1));
        this.hazards = Set.copyOf(hazards);
    }

    public Set<HazardClass> getHazards() {
        return hazards;
    }
}
