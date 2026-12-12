package com.hbm.port.material.hazmat;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;

/**
 * The ordinary gas mask. 1.7.10 built it on {@code ArmorMaterial.IRON} in the helmet slot, which
 * 1.20.1's {@link ArmorMaterials#IRON} reproduces (15 durability factor, {2, 6, 5, 2}, enchant 9),
 * and registered 0.07 radiation resistance in {@code HazmatRegistry}.
 *
 * <p>Filter installation, the hazard-class blacklist and the tinted goggles overlay belonged to
 * {@code ArmorUtil}/{@code ArmorRegistry}/{@code IGasMask}, none of which exist in the port yet, so
 * the mask is a plain helmet here. The paired filter item is registered and documented as inert.</p>
 */
public class HazmatGasMaskItem extends ArmorItem implements HazmatProtection {
    private final double radiationResistance;

    public HazmatGasMaskItem(double radiationResistance) {
        super(ArmorMaterials.IRON, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1));
        this.radiationResistance = radiationResistance;
    }

    @Override
    public double getRadiationResistance() {
        return radiationResistance;
    }
}
