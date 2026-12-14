package com.hbm.port.material.armor.mask;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

/** Port of {@code api.hbm.item.IGasMask} as used by {@code ArmorGasMask}/{@code ArmorHazmatMask}. */
public interface GasMask {
    /** {@code ArmorRegistry} entry of the mask itself, before any filter is fitted. */
    Set<HazardClass> getBaseHazards();

    /** Hazards the installed filter can never cover; empty for the full hazmat hoods. */
    Set<HazardClass> getBlacklist();

    ItemStack getFilter(ItemStack stack);

    void installFilter(ItemStack stack, ItemStack filter);

    void damageFilter(ItemStack stack, int damage);

    boolean isFilterApplicable(ItemStack stack, ItemStack filter);
}
