package com.hbm.port.weapon.mods;

import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModDrillFortune}: adds fortune levels to the drill's item stack on install
 * and removes them on uninstall, using the original {@code Enchantment.fortune} NBT.
 */
public class WeaponModDrillFortune extends WeaponModBase {

    int addFortune = 0;

    public WeaponModDrillFortune(int id, String slot, int fortune) {
        super(id, slot);
        this.setPriority(PRIORITY_ADDITIVE);
        this.addFortune = fortune;
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        return base;
    }

    @Override
    public void onInstall(ItemStack gun, ItemStack mod, int index) {
        int fortuneLvl = WeaponModManagerFortune.get(gun);
        fortuneLvl += this.addFortune;
        WeaponModManagerFortune.set(gun, fortuneLvl);
    }

    @Override
    public void onUninstall(ItemStack gun, ItemStack mod, int index) {
        int fortuneLvl = WeaponModManagerFortune.get(gun);
        fortuneLvl -= this.addFortune;
        WeaponModManagerFortune.set(gun, fortuneLvl);
    }
}
