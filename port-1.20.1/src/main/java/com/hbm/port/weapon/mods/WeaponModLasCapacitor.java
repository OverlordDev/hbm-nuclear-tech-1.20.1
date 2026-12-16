package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModLasCapacitor}: x1.05 damage, magazine capacity x3/2. */
public class WeaponModLasCapacitor extends WeaponModBase {

    public WeaponModLasCapacitor(int id) {
        super(id, "UNDERBARREL");
        this.setPriority(PRIORITY_MULTIPLICATIVE);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast((Float) base * 1.05F, base);
        if (key.equals(Receiver.O_MAGAZINE)) {
            MagazineStandard original = (MagazineStandard) base;
            WeaponModStackMag.DUMMY_FULL.acceptedBullets = original.acceptedBullets;
            WeaponModStackMag.DUMMY_FULL.capacity = original.capacity * 3 / 2;
            WeaponModStackMag.DUMMY_FULL.index = original.index;
            return cast(WeaponModStackMag.DUMMY_FULL, base);
        }
        return base;
    }
}
