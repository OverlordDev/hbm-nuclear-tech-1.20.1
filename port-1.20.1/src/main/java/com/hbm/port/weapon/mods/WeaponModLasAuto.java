package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModLasAuto}: x0.66 damage, full-auto, delay 5, removes the scope texture. */
public class WeaponModLasAuto extends WeaponModBase {

    public WeaponModLasAuto(int id) {
        super(id, "RECEIVER");
        this.setPriority(PRIORITY_SET);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast((Float) base * 0.66F, base);
        if (key.equals(Receiver.B_REFIREONHOLD)) return cast(true, base);
        if (key.equals(Receiver.I_DELAYAFTERFIRE)) return cast(5, base);
        if (key.equals(GunConfig.O_SCOPETEXTURE)) return cast(null, base);
        return base;
    }
}
