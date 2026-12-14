package com.hbm.port.api.energy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code api.hbm.energymk2.IBatteryItem}: an item that stores HE in its NBT under
 * {@link #getChargeTagName()}. The charge, charge rate and discharge rate are item properties, so
 * a battery item never needs a block entity to know its capacity.
 *
 * <p>{@code getCharge} on a fresh stack initialises the tag to the full capacity, exactly like the
 * original: batteries spawn charged and only discharge once they have been used.</p>
 */
public interface IBatteryItem {

    void chargeBattery(ItemStack stack, long amount);

    void setCharge(ItemStack stack, long amount);

    void dischargeBattery(ItemStack stack, long amount);

    long getCharge(ItemStack stack);

    long getMaxCharge(ItemStack stack);

    long getChargeRate(ItemStack stack);

    long getDischargeRate(ItemStack stack);

    /** NBT tag name of the long storing the power, {@code "charge"} unless overridden. */
    default String getChargeTagName() {
        return "charge";
    }

    static String getChargeTagName(ItemStack stack) {
        return ((IBatteryItem) stack.getItem()).getChargeTagName();
    }

    /** Empty copy of the passed stack; the original is not modified. */
    static ItemStack emptyBattery(ItemStack stack) {
        if (stack != null && stack.getItem() instanceof IBatteryItem) {
            ItemStack out = stack.copy();
            CompoundTag tag = new CompoundTag();
            tag.putLong(getChargeTagName(stack), 0L);
            out.setTag(tag);
            return out;
        }
        return ItemStack.EMPTY;
    }

    static ItemStack emptyBattery(Item item) {
        return item instanceof IBatteryItem ? emptyBattery(new ItemStack(item)) : ItemStack.EMPTY;
    }
}
