package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModOverride}: set-priority override of receiver base damage. */
public class WeaponModOverride extends WeaponModBase {

    protected final float baseDamage;

    public WeaponModOverride(int id, float baseDamage, String... slots) {
        super(id, slots);
        this.baseDamage = baseDamage;
        this.setPriority(PRIORITY_SET);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast(baseDamage, base);
        return base;
    }
}
