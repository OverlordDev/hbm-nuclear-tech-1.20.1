package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModLasShotgun}: x0.35 damage, x3 projectiles, +3 innate spread, no hipfire spread, L_CIRCLE crosshair. */
public class WeaponModLasShotgun extends WeaponModBase {

    public WeaponModLasShotgun(int id) {
        super(id, "BARREL");
        this.setPriority(PRIORITY_MULTIPLICATIVE);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast((Float) base * 0.35F, base);
        if (key.equals(Receiver.F_SPLITPROJECTILES)) return cast((Float) base * 3F, base);
        if (key.equals(Receiver.F_SPREADINNATE)) return cast((Float) base + 3F, base);
        if (key.equals(Receiver.F_SPREADHIPFIRE)) return cast(0F, base);
        /* Original Crosshair.L_CIRCLE; the port stores the crosshair name as a string. */
        if (key.equals(GunConfig.O_CROSSHAIR)) return cast("L_CIRCLE", base);
        return base;
    }
}
