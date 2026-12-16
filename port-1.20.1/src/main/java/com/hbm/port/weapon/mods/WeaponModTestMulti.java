package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModTestMulti}: triples rounds per cycle. */
public class WeaponModTestMulti extends WeaponModBase {

    public WeaponModTestMulti(int id, String... slots) {
        super(id, slots);
        this.setPriority(PRIORITY_MULT_FINAL);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (parent instanceof Receiver && key.equals(Receiver.I_ROUNDSPERCYCLE) && base instanceof Integer) {
            return cast((Integer) base * 3, base);
        }
        return base;
    }
}
