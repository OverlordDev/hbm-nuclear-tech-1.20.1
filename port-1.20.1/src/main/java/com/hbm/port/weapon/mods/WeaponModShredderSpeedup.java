package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModShredderSpeedup}: halves fire delay and dry-fire delay. */
public class WeaponModShredderSpeedup extends WeaponModBase {

    public WeaponModShredderSpeedup(int id) {
        super(id, "SPEED");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.I_DELAYAFTERFIRE)) return cast((Integer) base / 2, base);
        if (key.equals(Receiver.I_DELAYAFTERDRYFIRE)) return cast((Integer) base / 2, base);
        return base;
    }
}
