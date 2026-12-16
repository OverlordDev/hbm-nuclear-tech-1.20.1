package com.hbm.port.weapon.sedna2;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mags.MagazineElectricEngine}: the 1,000,000 HE
 * internal battery installed by the drill's electric-engine weapon mod. There is no bullet
 * config; the charge lives under the original {@code magcount<index>} key and the drill's
 * {@code IBatteryItem} methods charge and discharge it. No clamping on {@link #setAmount} mirrors
 * the original magazine; the drill's charge helpers clamp to {@link #getCapacity}.
 */
public class MagazineElectricEngine implements IMagazine {
    public static final String KEY_MAG_COUNT = "magcount";
    public static final String KEY_MAG_PREV = "magprev";
    public static final String KEY_MAG_AFTER = "magafter";

    public int index;
    public int capacity;

    public MagazineElectricEngine(int index, int capacity) {
        this.index = index;
        this.capacity = capacity;
    }

    @Override public BulletConfig getType(ItemStack stack, Inventory inventory) { return null; }
    @Override public int getCapacity(ItemStack stack) { return capacity; }
    @Override public int getAmount(ItemStack stack, Inventory inventory) { return getMagCount(stack, index); }

    @Override
    public void setAmount(ItemStack stack, int amount) {
        setMagCount(stack, index, amount);
    }

    @Override
    public void useUpAmmo(ItemStack stack, Inventory inventory, int amount) {
        setAmount(stack, Math.max(getAmount(stack, inventory) - amount, 0));
    }

    @Override public boolean canReload(ItemStack stack, Inventory inventory) { return false; }
    @Override public void reloadAction(ItemStack stack, Inventory inventory) { }
    @Override public boolean isInfinite(ItemStack stack) { return false; }

    public static int getMagCount(ItemStack stack, int index) {
        return ItemGunBase.getValueInt(stack, KEY_MAG_COUNT + index);
    }

    public static void setMagCount(ItemStack stack, int index, int value) {
        ItemGunBase.setValueInt(stack, KEY_MAG_COUNT + index, value);
    }
}
