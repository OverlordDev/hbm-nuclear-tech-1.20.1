package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModLiberatorSpeedloader}: replaces the Liberator's single-round magazine
 * with the shared full-reload 4-round magazine and copies the accepted shells on first use.
 * The reload latch animation override ({@code FUN_ANIMNATIONS}) is not representable in the port.
 */
public class WeaponModLiberatorSpeedloader extends WeaponModBase {

    public static final MagazineStandard MAG = MagazineStandard.full(0, 4);

    public WeaponModLiberatorSpeedloader(int id) {
        super(id, "SPEEDLOADER");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (parent instanceof Receiver && base instanceof MagazineStandard original
                && key.equals(Receiver.O_MAGAZINE)) {
            if (MAG.acceptedBullets.isEmpty()) MAG.acceptedBullets.addAll(original.acceptedBullets);
            return cast(MAG, base);
        }
        return base;
    }
}
