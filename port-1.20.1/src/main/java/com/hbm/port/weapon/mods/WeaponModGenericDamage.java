package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModGenericDamage}: +15% receiver base damage, multiplicative priority. */
public class WeaponModGenericDamage extends WeaponModBase {

    public WeaponModGenericDamage(int id) {
        super(id, "GENERIC_DAMAGE");
        this.setPriority(PRIORITY_MULTIPLICATIVE);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (parent instanceof Receiver && key.equals(Receiver.F_BASEDAMAGE) && base instanceof Float) {
            return cast((Float) base * 1.15F, base);
        }
        return base;
    }
}
