package com.hbm.port.weapon;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mags.IMagazine}, cut down to the energy magazine used
 * by the B92. Amounts live in the gun's NBT so they survive save/load and sync.
 */
public interface IMagazine {
    int getCapacity(ItemStack stack);
    int getAmount(ItemStack stack, Inventory inventory);
    void setAmount(ItemStack stack, int amount);
    BulletConfig getType(ItemStack stack, Inventory inventory);
    boolean canReload(ItemStack stack, Inventory inventory);
    void reloadAction(ItemStack stack, Inventory inventory);
    void useUpAmmo(ItemStack stack, Inventory inventory, int amount);
    boolean isInfinite(ItemStack stack);
}
