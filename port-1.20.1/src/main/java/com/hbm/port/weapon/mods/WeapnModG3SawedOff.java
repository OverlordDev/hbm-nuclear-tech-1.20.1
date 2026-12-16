package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeapnModG3SawedOff}: draw duration 5 on the G3 family. The original equip
 * animation override ({@code FUN_ANIMNATIONS}) is not representable in the port.
 */
public class WeapnModG3SawedOff extends WeaponModBase {

    public WeapnModG3SawedOff(int id) {
        super(id, "SHIELD");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.I_DRAWDURATION)) return cast(5, base);
        return base;
    }
}
