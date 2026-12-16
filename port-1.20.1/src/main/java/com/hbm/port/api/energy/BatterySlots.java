package com.hbm.port.api.energy;

import com.hbm.port.item.battery.ItemBatteryCreative;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code Library.chargeTEFromItems} / {@code Library.chargeItemsFromTE} (1.7.10
 * {@code com.hbm.lib.Library}): the two directions in which a machine trades energy with the
 * battery item sitting in one of its inventory slots, one call per tick.
 *
 * <p>{@link #chargeTEFromItems} (battery supplies machine): a creative battery fills the buffer
 * to {@code maxPower} outright; any other {@link IBatteryItem} discharges
 * {@code min(maxPower - power, dischargeRate, charge)} into the buffer. The stack stays in its
 * slot even at zero charge (the original has no empty-stack replacement), and a non-battery or
 * empty slot leaves {@code power} untouched. There is deliberately no extra clamping: with
 * {@code power > maxPower} the original passes a negative amount to
 * {@code dischargeBattery}, exactly as mirrored here.</p>
 *
 * <p>{@link #chargeItemsFromTE} (machine supplies battery): {@code power < 0} collapses to 0 and
 * {@code power > maxPower} collapses to {@code maxPower} before anything moves; a creative
 * battery drains the buffer to 0 without accepting charge; any other battery item charges by
 * {@code min(power, chargeRate, maxCharge - charge)}.</p>
 */
public final class BatterySlots {

    private BatterySlots() { }

    /** True for every stack the original helpers act on (including the creative battery). */
    public static boolean isBatteryItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof IBatteryItem;
    }

    /** Slot acceptance check used by containers and menus for dedicated battery slots. */
    public static boolean mayPlace(ItemStack stack) {
        return isBatteryItem(stack);
    }

    /** {@code Library.chargeTEFromItems} for one stack: fills the buffer from the battery. */
    public static long chargeTEFromItems(ItemStack stack, long power, long maxPower) {
        if (stack == null || stack.isEmpty()) return power;
        if (stack.getItem() instanceof ItemBatteryCreative) return maxPower;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getDischargeRate(stack);
            long toDischarge = Math.min(Math.min(maxPower - power, batRate), batCharge);
            battery.dischargeBattery(stack, toDischarge);
            power += toDischarge;
        }
        return power;
    }

    /** {@code Library.chargeItemsFromTE} for one stack: charges the battery from the buffer. */
    public static long chargeItemsFromTE(ItemStack stack, long power, long maxPower) {
        if (power < 0) return 0;
        if (power > maxPower) return maxPower;
        if (stack == null || stack.isEmpty()) return power;
        if (stack.getItem() instanceof ItemBatteryCreative) return 0;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batMax = battery.getMaxCharge(stack);
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getChargeRate(stack);
            long toCharge = Math.min(Math.min(power, batRate), batMax - batCharge);
            power -= toCharge;
            battery.chargeBattery(stack, toCharge);
        }
        return power;
    }

    /** {@code Library.chargeTEFromItems(ItemStack[] slots, int index, ...)} signature. */
    public static long chargeTEFromItems(ItemStack[] slots, int index, long power, long maxPower) {
        return chargeTEFromItems(slots == null || index < 0 || index >= slots.length ? null : slots[index], power, maxPower);
    }

    /** {@code Library.chargeItemsFromTE(ItemStack[] slots, int index, ...)} signature. */
    public static long chargeItemsFromTE(ItemStack[] slots, int index, long power, long maxPower) {
        return chargeItemsFromTE(slots == null || index < 0 || index >= slots.length ? null : slots[index], power, maxPower);
    }

    /** {@code Library.chargeTEFromItems} over a {@link NonNullList} inventory (port containers). */
    public static long chargeTEFromItems(NonNullList<ItemStack> slots, int index, long power, long maxPower) {
        return chargeTEFromItems(slots == null || index < 0 || index >= slots.size() ? null : slots.get(index), power, maxPower);
    }

    /** {@code Library.chargeItemsFromTE} over a {@link NonNullList} inventory (port containers). */
    public static long chargeItemsFromTE(NonNullList<ItemStack> slots, int index, long power, long maxPower) {
        return chargeItemsFromTE(slots == null || index < 0 || index >= slots.size() ? null : slots.get(index), power, maxPower);
    }

    /** {@code Library.chargeTEFromItems} over a {@link Container} inventory (port containers). */
    public static long chargeTEFromItems(Container slots, int index, long power, long maxPower) {
        return chargeTEFromItems(slots == null || index < 0 || index >= slots.getContainerSize() ? null : slots.getItem(index), power, maxPower);
    }

    /** {@code Library.chargeItemsFromTE} over a {@link Container} inventory (port containers). */
    public static long chargeItemsFromTE(Container slots, int index, long power, long maxPower) {
        return chargeItemsFromTE(slots == null || index < 0 || index >= slots.getContainerSize() ? null : slots.getItem(index), power, maxPower);
    }
}
