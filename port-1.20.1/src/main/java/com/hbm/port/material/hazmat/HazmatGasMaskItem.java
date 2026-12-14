package com.hbm.port.material.hazmat;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.mask.GasMaskArmorItem;
import java.util.Set;
import net.minecraft.world.item.ArmorMaterials;

/**
 * The ordinary gas mask: {@code ArmorGasMask} on {@code ArmorMaterial.IRON} (165 durability,
 * defense 2, enchantment 9, iron repair), 0.07 radiation resistance, SAND+LIGHT of its own and
 * a blistering blacklist. The filter slot itself is the mask slice's {@code GasMaskFilters}.
 */
public class HazmatGasMaskItem extends GasMaskArmorItem {
    public HazmatGasMaskItem(double radiationResistance) {
        super(ArmorMaterials.IRON, radiationResistance,
                Set.of(HazardClass.SAND, HazardClass.LIGHT), Set.of(HazardClass.GAS_BLISTERING));
    }
}
