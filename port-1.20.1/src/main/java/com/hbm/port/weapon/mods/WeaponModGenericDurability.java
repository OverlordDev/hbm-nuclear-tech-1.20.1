package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModGenericDurability}: doubles gun durability, multiplicative priority. */
public class WeaponModGenericDurability extends WeaponModBase {

    public WeaponModGenericDurability(int id) {
        super(id, "GENERIC_DURABILITY");
        this.setPriority(PRIORITY_MULTIPLICATIVE);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (parent instanceof GunConfig && key.equals(GunConfig.F_DURABILITY) && base instanceof Float) {
            return cast((Float) base * 2F, base);
        }
        return base;
    }
}
