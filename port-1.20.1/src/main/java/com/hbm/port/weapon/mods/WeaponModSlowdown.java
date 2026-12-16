package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModSlowdown}: doubles fire delay and zeroes innate spread. */
public class WeaponModSlowdown extends WeaponModBase {

    public WeaponModSlowdown(int id) {
        super(id, "SPEED");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.I_DELAYAFTERFIRE)) return cast((Integer) base * 2, base);
        if (key.equals(Receiver.F_SPREADINNATE)) return cast(0F, base);
        return base;
    }
}
