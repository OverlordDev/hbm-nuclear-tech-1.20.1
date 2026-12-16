package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModMASBayonet}: identical data changes to the Carbine bayonet, applied to
 * the MAS-36. The original MAS-36 STAB animation/orchestra stab is not representable and is
 * documented as reduced.
 */
public class WeaponModMASBayonet extends WeaponModBase {

    public WeaponModMASBayonet(int id) {
        super(id, "BAYONET");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.I_INSPECTDURATION)) return cast(30, base);
        if (key.equals(GunConfig.CON_ONPRESSSECONDARY)) return cast(WeaponModCarbineBayonet.SMACK_A_FUCKER, base);
        if (key.equals(GunConfig.I_INSPECTCANCEL)) return cast(false, base);
        return base;
    }
}
