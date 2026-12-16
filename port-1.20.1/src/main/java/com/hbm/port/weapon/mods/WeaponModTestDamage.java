package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModTestDamage}: multiplies receiver base damage by 1.5. */
public class WeaponModTestDamage extends WeaponModBase {

    public WeaponModTestDamage(int id, String... slots) {
        super(id, slots);
        this.setPriority(PRIORITY_MULT_FINAL);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (parent instanceof Receiver && key.equals(Receiver.F_BASEDAMAGE) && base instanceof Float) {
            return cast((Float) base * 1.5F, base);
        }
        return base;
    }
}
