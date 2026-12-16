package com.hbm.port.weapon.sedna2;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mags.MagazineFluid}: the chemthrower's 3000 mB fluid
 * tank. The original stored the fluid type id under {@code magtype<index>} and the mB amount under
 * {@code magcount<index>}; both keys are kept. There is no BulletConfig involved, so
 * {@link #getType(ItemStack, Inventory)} returns null and {@code ItemGunChemthrower}'s original
 * canFight/fire lambdas perform the firing.
 */
public class MagazineFluid implements IMagazine {
    public static final String KEY_MAG_COUNT = "magcount";
    public static final String KEY_MAG_TYPE = "magtype";
    public static final String KEY_MAG_PREV = "magprev";
    public static final String KEY_MAG_AFTER = "magafter";

    public final int index;
    public final int capacity;

    public MagazineFluid(int index, int capacity) {
        this.index = index;
        this.capacity = capacity;
    }

    public HbmFluid getFluidType(ItemStack stack) {
        return HbmFluids.fromId(getMagType(stack, index));
    }

    public void setFluidType(ItemStack stack, HbmFluid fluid) {
        setMagType(stack, index, fluid == null ? 0 : fluid.getId());
    }

    @Override public BulletConfig getType(ItemStack stack, Inventory inventory) { return null; }
    @Override public int getCapacity(ItemStack stack) { return capacity; }
    @Override public int getAmount(ItemStack stack, Inventory inventory) { return getMagCount(stack, index); }

    @Override
    public void setAmount(ItemStack stack, int amount) {
        setMagCount(stack, index, Math.max(0, Math.min(capacity, amount)));
    }

    @Override
    public void useUpAmmo(ItemStack stack, Inventory inventory, int amount) {
        setAmount(stack, getAmount(stack, inventory) - amount);
    }

    @Override public boolean canReload(ItemStack stack, Inventory inventory) { return false; }
    @Override public void reloadAction(ItemStack stack, Inventory inventory) { }
    @Override public boolean isInfinite(ItemStack stack) { return false; }

    public static int getMagType(ItemStack stack, int index) {
        return ItemGunBase.getValueInt(stack, KEY_MAG_TYPE + index);
    }
    public static void setMagType(ItemStack stack, int index, int value) {
        ItemGunBase.setValueInt(stack, KEY_MAG_TYPE + index, value);
    }
    public static int getMagCount(ItemStack stack, int index) {
        return ItemGunBase.getValueInt(stack, KEY_MAG_COUNT + index);
    }
    public static void setMagCount(ItemStack stack, int index, int value) {
        ItemGunBase.setValueInt(stack, KEY_MAG_COUNT + index, value);
    }
}
