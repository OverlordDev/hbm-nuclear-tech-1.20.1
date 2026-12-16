package com.hbm.port.item.loot2;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.armor.ArmorTaurun}: an {@code ArmorFSB} piece whose constructor
 * calls {@code setMaxDamage(0)}, making every piece undamageable. The worn model's custom OBJ
 * textures have no port renderer, so the pieces keep the original starmetal armor layers
 * through {@link HbmArmorItem}. All four pieces share the helmet's cloned abilities
 * (damage boost 20/0, step size 1, rad resist 0.125, FULL_PACKAGE hazard classes); the HAT
 * hide flag has no port field.
 */
public class TaurunArmorItem extends HbmArmorItem {
    public TaurunArmorItem(ArmorMaterial material, ArmorItem.Type type, String texture,
                           ArmorAbilities abilities, Properties properties) {
        super(material, type, texture, abilities, properties);
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }
}
