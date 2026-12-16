package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModChoke}: halves ammo spread (x0.5). */
public class WeaponModChoke extends WeaponModBase {

    public WeaponModChoke(int id) {
        super(id, "BARREL");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.F_SPREADAMMO)) return cast((Float) base * 0.5F, base);
        return base;
    }
}
