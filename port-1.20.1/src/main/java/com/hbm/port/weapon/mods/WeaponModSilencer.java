package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModSilencer}: replaces the fire sound with the silenced sound. */
public class WeaponModSilencer extends WeaponModBase {

    public WeaponModSilencer(int id) {
        super(id, "SILENCER");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.S_FIRESOUND)) {
            if (WeaponModManager.isItem(gun, "gun_amat")) return cast("hbm:weapon.silencerShoot", base);
            return cast("hbm:weapon.fire.silenced", base);
        }
        return base;
    }
}
