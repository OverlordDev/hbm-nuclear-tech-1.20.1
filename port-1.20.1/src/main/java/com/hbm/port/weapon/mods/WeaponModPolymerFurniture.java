package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModPolymerFurniture}: replaces the G3 recoil lambda with the softer
 * 0.125 gaussian. The port Receiver stores recoil as gaussian parameters rather than a camera
 * lambda, so the eval returns the matching {@link WeaponModManager.Recoil} spec.
 */
public class WeaponModPolymerFurniture extends WeaponModBase {

    public static final WeaponModManager.Recoil LAMBDA_RECOIL_G3 =
            new WeaponModManager.Recoil(0F, 0.125F, 0F, 0.125F);

    public WeaponModPolymerFurniture(int id) {
        super(id, "FURNITURE");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.CON_ONRECOIL)) return cast(LAMBDA_RECOIL_G3, base);
        return base;
    }
}
