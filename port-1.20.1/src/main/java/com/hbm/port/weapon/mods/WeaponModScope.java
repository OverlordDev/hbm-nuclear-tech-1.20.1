package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModScope}: installs the original scope overlay textures
 * ({@code textures/misc/scope_44.png} on the heavy revolver, {@code scope_tool.png} on utility
 * guns, {@code scope_bolt.png} otherwise) and hides the crosshair. Client scope rendering itself
 * remains absent from the port.
 */
public class WeaponModScope extends WeaponModBase {

    public WeaponModScope(int id) {
        super(id, "SCOPE");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.O_SCOPETEXTURE)) {
            if (WeaponModManager.isItem(gun, "gun_heavy_revolver")) {
                return cast("textures/misc/scope_44.png", base);
            }
            if (gun.getItem() instanceof ItemGunBase item && item.quality == WeaponQuality.UTILITY) {
                return cast("textures/misc/scope_tool.png", base);
            }
            return cast("textures/misc/scope_bolt.png", base);
        }
        if (key.equals(GunConfig.B_HIDECROSSHAIR)) return cast(true, base);
        return base;
    }
}
