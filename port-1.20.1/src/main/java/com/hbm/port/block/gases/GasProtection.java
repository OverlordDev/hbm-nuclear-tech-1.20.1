package com.hbm.port.block.gases;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.GasMask;
import com.hbm.port.material.armor.mask.MaskProtection;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Helmet hazard check of {@code ArmorRegistry.hasProtection(entity, 3, hazard)} /
 * {@code hasAllProtection} and {@code ArmorUtil.damageGasMaskFilter(entity, 1)}.
 *
 * <p>Original slot 3 is the helmet (1.7.10 equipment index 4). The protection list is the ported
 * mask protection ({@link MaskProtection}: mask base hazards plus the fitted filter minus the
 * mask's blacklist) plus the {@code ArmorFSB} hazard list carried by {@code HbmArmorItem}
 * helmets (powered armour). The original {@code ArmorModHandler} helmet-only attachment recursion
 * is not ported.</p>
 */
public final class GasProtection {
    private GasProtection() { }

    public static Set<HazardClass> getProtection(LivingEntity living) {
        ItemStack helmet = living.getItemBySlot(EquipmentSlot.HEAD);
        EnumSet<HazardClass> protection = EnumSet.noneOf(HazardClass.class);
        protection.addAll(MaskProtection.getProtection(helmet));
        if (helmet.getItem() instanceof HbmArmorItem armor) {
            protection.addAll(armor.getAbilities().hazardClasses());
        }
        return protection;
    }

    public static boolean hasProtection(LivingEntity living, HazardClass hazard) {
        return getProtection(living).contains(hazard);
    }

    public static boolean hasAllProtection(LivingEntity living, HazardClass... hazards) {
        return getProtection(living).containsAll(Set.of(hazards));
    }

    /** {@code ArmorUtil.damageGasMaskFilter(entity, damage)}: only IGasMask helmets hold a filter. */
    public static void damageGasMaskFilter(LivingEntity living, int damage) {
        ItemStack helmet = living.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.getItem() instanceof GasMask mask) mask.damageFilter(helmet, damage);
    }
}
