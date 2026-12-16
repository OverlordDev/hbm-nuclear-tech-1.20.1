package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModTestFirerate}: halves fire delay (minimum 1) on any receiver. */
public class WeaponModTestFirerate extends WeaponModBase {

    public WeaponModTestFirerate(int id, String... slots) {
        super(id, slots);
        this.setPriority(PRIORITY_MULT_FINAL);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (parent instanceof Receiver && key.equals(Receiver.I_DELAYAFTERFIRE) && base instanceof Integer) {
            return cast(Math.max((Integer) base / 2, 1), base);
        }
        return base;
    }
}
