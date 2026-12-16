package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModUziSaturnite}: durability x5 and base damage +3 on the Uzi family. */
public class WeaponModUziSaturnite extends WeaponModBase {

    public WeaponModUziSaturnite(int id) {
        super(id, "FURNITURE");
        this.setPriority(PRIORITY_ADDITIVE);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.F_DURABILITY)) return cast((Float) base * 5F, base);
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast((Float) base + 3F, base);
        return base;
    }
}
