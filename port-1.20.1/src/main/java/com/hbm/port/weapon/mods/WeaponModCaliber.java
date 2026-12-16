package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.MagazineBelt;
import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModCaliber}: replaces the receiver's magazine with a dummy holding the
 * new accepted bullet configs and capacity, and overrides receiver base damage. The dummy
 * magazines are shared static instances exactly like the original.
 */
public class WeaponModCaliber extends WeaponModBase {

    protected static final MagazineStandard DUMMY_SINGLE = MagazineStandard.single(0, 0);
    protected static final MagazineStandard DUMMY_FULL = MagazineStandard.full(0, 0);
    protected static final MagazineBelt DUMMY_BELT = new MagazineBelt();
    protected final List<BulletConfig> cfg = new ArrayList<>();
    protected final int count;
    protected final float baseDamage;

    public WeaponModCaliber(int id, int count, float baseDamage, BulletConfig... cfg) {
        super(id, "CALIBER");
        this.setPriority(PRIORITY_SET);
        for (BulletConfig conf : cfg) this.cfg.add(conf);
        this.count = count;
        this.baseDamage = baseDamage;
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.O_MAGAZINE)) {
            if (base instanceof MagazineStandard original) {
                MagazineStandard dummy = original.incremental ? DUMMY_SINGLE : DUMMY_FULL;
                dummy.acceptedBullets = cfg;
                dummy.capacity = count;
                dummy.index = original.index;
                return cast(dummy, base);
            }
            if (base instanceof MagazineBelt) {
                DUMMY_BELT.acceptedBullets = cfg;
                return cast(DUMMY_BELT, base);
            }
        }
        if (key.equals(Receiver.F_BASEDAMAGE)) return cast(baseDamage, base);
        return base;
    }

    /* adding or removing a caliber mod annihilates the loaded rounds */
    @Override public void onInstall(ItemStack gun, ItemStack mod, int index) { WeaponModManager.changedMagState(); }
    @Override public void onUninstall(ItemStack gun, ItemStack mod, int index) { WeaponModManager.changedMagState(); }
}
