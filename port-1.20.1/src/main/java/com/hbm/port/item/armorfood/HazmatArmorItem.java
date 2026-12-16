package com.hbm.port.item.armorfood;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.hazmat.HazmatProtection;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * {@code ArmorFSB} piece whose radiation protection came from the separate full-set
 * {@code HazmatRegistry} registration (starmetal 1.0, CMB 1.3, schrabidium 3.0) rather than from
 * the item's {@code setRadResist} field. The per-slot share is the original helmet 0.2 / chest
 * 0.4 / legs 0.3 / boots 0.1, so the four worn pieces sum to the exact registry coefficient.
 */
public class HazmatArmorItem extends HbmArmorItem {
    private final double hazmatResistance;

    public HazmatArmorItem(HbmArmorMaterial material, ArmorItem.Type type, String outerTexture,
            String innerTexture, ArmorAbilities abilities, double hazmatResistance) {
        super(material, type, outerTexture, innerTexture, abilities, new Item.Properties().stacksTo(1));
        this.hazmatResistance = hazmatResistance;
    }

    public double hazmatResistance() {
        return hazmatResistance;
    }

    @Override
    public double getRadiationResistance() {
        return hazmatResistance * HazmatProtection.share(getType());
    }
}
