package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModGreasegun}: durability x3, base damage +2, innate spread 0, fire delay /2.
 * The original casing-eject orchestra override ({@code CON_ORCHESTRA}) is client/animation logic
 * that the port gun framework does not have and is documented as reduced.
 */
public class WeaponModGreasegun extends WeaponModBase {

    public WeaponModGreasegun(int id) {
        super(id, "FURNITURE");
        this.setPriority(PRIORITY_ADDITIVE);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.F_DURABILITY)) return cast((Float) base * 3F, base);
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast((Float) base + 2F, base);
        if (key.equals(Receiver.F_SPREADINNATE)) return cast(0F, base);
        if (key.equals(Receiver.I_DELAYAFTERFIRE)) return cast((Integer) base / 2, base);
        return base;
    }
}
