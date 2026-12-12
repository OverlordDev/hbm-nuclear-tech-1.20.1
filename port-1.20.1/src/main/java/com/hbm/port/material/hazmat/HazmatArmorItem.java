package com.hbm.port.material.hazmat;

import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;

/**
 * A hazmat suit piece. All vanilla armour behaviour (slot, defense, durability, repair) comes
 * from the original 1.7.10 {@code ArmorMaterial}; this subclass only adds the radiation
 * coefficient the original {@code HazmatRegistry} assigned to the item.
 *
 * <p>The original helmets also carried the {@code ArmorHazmat} blur overlay and the red and grey
 * ones used custom M65 models with their own 32x32 model textures. Neither the overlay renderer
 * nor the models exist in this port, so every helmet uses the set's ordinary armour layer and is
 * otherwise plain armour. The full-set bonus itself is just the four independent registry entries
 * in 1.7.10, so the per-piece values below are the complete original behaviour.</p>
 */
public class HazmatArmorItem extends HbmArmorItem implements HazmatProtection {
    private final double fullSetResistance;

    public HazmatArmorItem(HbmArmorMaterial material, ArmorItem.Type type, String outerTexture,
            String innerTexture, double fullSetResistance) {
        super(material, type, outerTexture, innerTexture, new Item.Properties().stacksTo(1));
        this.fullSetResistance = fullSetResistance;
    }

    /** The original {@code HazmatRegistry} full-set coefficient: 0.6, 1.0, 2.0 or 1.7. */
    public double getFullSetResistance() {
        return fullSetResistance;
    }

    @Override
    public double getRadiationResistance() {
        return fullSetResistance * HazmatProtection.share(getType());
    }
}
