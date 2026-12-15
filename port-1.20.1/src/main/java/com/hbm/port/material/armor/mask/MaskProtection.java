package com.hbm.port.material.armor.mask;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

/**
 * {@code ArmorRegistry.getProtectionFromItem}: the mask's own entry plus the fitted filter's
 * entry minus the mask's blacklist, then the original {@code ArmorModHandler} recursion over
 * every fitted mod (so a gas-mask attachment on any helmet contributes its own protection).
 */
public final class MaskProtection {
    private MaskProtection() { }

    public static Set<HazardClass> getProtection(ItemStack stack) {
        Set<HazardClass> protection = EnumSet.noneOf(HazardClass.class);
        if (stack == null || stack.isEmpty()) return protection;
        if (stack.getItem() instanceof GasMask mask) {
            protection.addAll(mask.getBaseHazards());
            ItemStack filter = mask.getFilter(stack);
            if (filter != null && filter.getItem() instanceof MaskFilterItem filterItem) {
                for (HazardClass hazard : filterItem.getHazards()) {
                    if (!mask.getBlacklist().contains(hazard)) protection.add(hazard);
                }
            }
        } else if (stack.getItem() instanceof PlainMaskItem plain) {
            protection.addAll(plain.getHazards());
        }
        if (ArmorModHandler.hasMods(stack)) {
            for (ItemStack mod : ArmorModHandler.pryMods(stack)) {
                if (mod != null) protection.addAll(getProtection(mod));
            }
        }
        return protection;
    }

    public static boolean hasProtection(ItemStack stack, HazardClass hazard) {
        return getProtection(stack).contains(hazard);
    }

    public static boolean hasAllProtection(ItemStack stack, HazardClass... hazards) {
        return getProtection(stack).containsAll(Set.of(hazards));
    }
}
