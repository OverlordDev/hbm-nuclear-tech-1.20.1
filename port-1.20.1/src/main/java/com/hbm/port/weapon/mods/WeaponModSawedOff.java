package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModSawedOff}: innate spread floor 0.025, ammo spread x1.5, damage x1.35,
 * and draw 5 plus the short-barrel animations on the Maresleg. The animation override is not
 * representable in the port and is documented as reduced.
 */
public class WeaponModSawedOff extends WeaponModBase {

    public WeaponModSawedOff(int id) {
        super(id, "BARREL");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.F_SPREADINNATE)) return cast(Math.max(0.025F, (Float) base), base);
        if (key.equals(Receiver.F_SPREADAMMO)) return cast((Float) base * 1.5F, base);
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast((Float) base * 1.35F, base);
        if (WeaponModManager.isItem(gun, "gun_maresleg")) {
            if (key.equals(GunConfig.I_DRAWDURATION)) return cast(5, base);
        }
        return base;
    }
}
