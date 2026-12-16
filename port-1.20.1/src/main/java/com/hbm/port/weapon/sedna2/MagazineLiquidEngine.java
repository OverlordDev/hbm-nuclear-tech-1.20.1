package com.hbm.port.weapon.sedna2;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mags.MagazineLiquidEngine}: the 4000 mB fuel tank of
 * the mining drill. The original accepted four liquid fuels (gasoline, leaded gasoline, coal gas
 * and leaded coal gas), returned the first accepted type and stored the amount under
 * {@code magcount<index>}. No BulletConfig is involved; the drill's original onFire lambda runs
 * from {@code ItemGunBase.fireReceiver}.
 */
public class MagazineLiquidEngine implements IMagazine {
    public static final String KEY_MAG_COUNT = "magcount";
    public static final String KEY_MAG_PREV = "magprev";
    public static final String KEY_MAG_AFTER = "magafter";

    /* mutable like the original MagazineLiquidEngine fields, adjusted by weapon-mod dummies */
    public int index;
    public int capacity;
    public List<HbmFluid> acceptedTypes;

    public MagazineLiquidEngine(int index, int capacity, HbmFluid... acceptedTypes) {
        this.index = index;
        this.capacity = capacity;
        this.acceptedTypes = List.of(acceptedTypes);
    }

    public HbmFluid getFluidType() {
        return acceptedTypes.isEmpty() ? null : acceptedTypes.get(0);
    }

    public boolean accepts(HbmFluid fluid) {
        return fluid != null && acceptedTypes.contains(fluid);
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
        setAmount(stack, Math.max(this.getAmount(stack, inventory) - amount, 0));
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
