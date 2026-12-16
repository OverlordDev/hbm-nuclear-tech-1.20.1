package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModStackMag}: expands single/full reload magazines to 3/2 capacity using
 * the same shared dummies as the original. The port's MagazineStandard covers both the original
 * MagazineSingleReload and MagazineFullReload variants via its {@code incremental} flag.
 */
public class WeaponModStackMag extends WeaponModBase {

    public static final MagazineStandard DUMMY_SINGLE = MagazineStandard.single(0, 0);
    public static final MagazineStandard DUMMY_FULL = MagazineStandard.full(0, 0);

    public WeaponModStackMag(int id) {
        super(id, "MAG");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.O_MAGAZINE)) {
            if (base instanceof MagazineStandard original) {
                MagazineStandard dummy = original.incremental ? DUMMY_SINGLE : DUMMY_FULL;
                dummy.acceptedBullets = original.acceptedBullets;
                dummy.capacity = original.capacity * 3 / 2;
                dummy.index = original.index;
                return cast(dummy, base);
            }
        }
        return base;
    }

    @Override public void onInstall(ItemStack gun, ItemStack mod, int index) { WeaponModManager.changedMagState(); }
    @Override public void onUninstall(ItemStack gun, ItemStack mod, int index) { WeaponModManager.changedMagState(); }
}
