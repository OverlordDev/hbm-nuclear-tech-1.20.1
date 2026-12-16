package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModMinigunSpeedup}: rounds per cycle x3 and innate spread x1.5. */
public class WeaponModMinigunSpeedup extends WeaponModBase {

    public WeaponModMinigunSpeedup(int id) {
        super(id, "SPEED");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.I_ROUNDSPERCYCLE)) return cast((Integer) base * 3, base);
        if (key.equals(Receiver.F_SPREADINNATE)) return cast((Float) base * 1.5F, base);
        return base;
    }
}
