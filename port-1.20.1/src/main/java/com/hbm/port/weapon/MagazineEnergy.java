package com.hbm.port.weapon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Built-in energy store of the B92. The original {@code GunB92} kept its charge in the integer NBT
 * key {@code energy} and capped it implicitly through the overcharge rule
 * ({@code if(getPower(stack) > 10)}); this magazine keeps the same key, the same 0..10 range and
 * exposes it as a Sedna-style magazine.
 */
public class MagazineEnergy implements IMagazine {
    public static final String NBT_ENERGY = "energy";

    protected final int capacity;
    protected final BulletConfig type;

    public MagazineEnergy(int capacity, BulletConfig type) {
        this.capacity = capacity;
        this.type = type;
    }

    @Override public int getCapacity(ItemStack stack) { return capacity; }
    @Override public boolean isInfinite(ItemStack stack) { return false; }
    @Override public BulletConfig getType(ItemStack stack, Inventory inventory) { return type; }

    @Override
    public int getAmount(ItemStack stack, Inventory inventory) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(capacity, tag.getInt(NBT_ENERGY)));
    }

    @Override
    public void setAmount(ItemStack stack, int amount) {
        stack.getOrCreateTag().putInt(NBT_ENERGY, Math.max(0, Math.min(capacity, amount)));
    }

    @Override
    public boolean canReload(ItemStack stack, Inventory inventory) {
        return getAmount(stack, inventory) < capacity;
    }

    /** One charge per charge cycle, matching the original {@code setPower(getPower(stack) + 1)}. */
    @Override
    public void reloadAction(ItemStack stack, Inventory inventory) {
        setAmount(stack, getAmount(stack, inventory) + 1);
    }

    @Override
    public void useUpAmmo(ItemStack stack, Inventory inventory, int amount) {
        setAmount(stack, getAmount(stack, inventory) - amount);
    }
}
