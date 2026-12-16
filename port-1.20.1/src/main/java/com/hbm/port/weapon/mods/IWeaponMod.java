package com.hbm.port.weapon.mods;

import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.items.weapon.sedna.mods.IWeaponMod}. */
public interface IWeaponMod {

    /** Lower numbers get installed and therefore evaluated first. Important when multiplicative and additive bonuses are supposed to stack. */
    int getModPriority();
    String[] getSlots();
    /** Evaluates the upgrade against a base value. The parent is the holder of the base value (GunConfig, Receiver, ...). */
    <T> T eval(T base, ItemStack gun, String key, Object parent);

    default void onInstall(ItemStack gun, ItemStack mod, int index) { }
    default void onUninstall(ItemStack gun, ItemStack mod, int index) { }
}
