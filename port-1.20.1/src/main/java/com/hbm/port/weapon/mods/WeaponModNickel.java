package com.hbm.port.weapon.mods;

import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModNickel}: the Two Nickels / Two Gold Doubloons slot upgrades for the
 * N-I-4-N-I. The original eval is a no-op; the items only occupy the {@code COIN1}/{@code COIN2}
 * slots and raise the coin cap in the unported {@code ItemGunNI4NI} tick. In this port the gun is
 * the generic ItemGunStandard without the coin tick/secondary throw, so the item data, slot and
 * applicability are exact and the visual/coin effect is documented as reduced.
 */
public class WeaponModNickel extends WeaponModBase {

    public WeaponModNickel(int id, String name) {
        super(id, name);
        this.setPriority(PRIORITY_SET);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        return base;
    }
}
