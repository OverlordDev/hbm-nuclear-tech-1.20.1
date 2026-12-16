package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.Receiver;
import com.hbm.port.weapon.sedna2.MagazineElectricEngine;
import com.hbm.port.weapon.sedna2.MagazineLiquidEngine;
import net.minecraft.world.item.ItemStack;

/** Port of {@code WeaponModCanisters}: triples the capacity of liquid and electric drill engines. */
public class WeaponModCanisters extends WeaponModBase {

    protected static final MagazineLiquidEngine DUMMY_LIQUID = new MagazineLiquidEngine(0, 0);
    protected static final MagazineElectricEngine DUMMY_ELECTRIC = new MagazineElectricEngine(0, 0);

    public WeaponModCanisters(int id) {
        super(id, "CANISTERS");
        this.setPriority(PRIORITY_MULT_FINAL);
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(Receiver.O_MAGAZINE)) {
            if (base instanceof MagazineLiquidEngine original) {
                DUMMY_LIQUID.acceptedTypes = original.acceptedTypes;
                DUMMY_LIQUID.capacity = original.capacity * 3;
                DUMMY_LIQUID.index = original.index;
                return cast(DUMMY_LIQUID, base);
            }
            if (base instanceof MagazineElectricEngine original) {
                DUMMY_ELECTRIC.capacity = original.capacity * 3;
                DUMMY_ELECTRIC.index = original.index;
                return cast(DUMMY_ELECTRIC, base);
            }
        }
        return base;
    }

    @Override public void onInstall(ItemStack gun, ItemStack mod, int index) { WeaponModManager.changedMagState(); }
    @Override public void onUninstall(ItemStack gun, ItemStack mod, int index) { WeaponModManager.changedMagState(); }
}
