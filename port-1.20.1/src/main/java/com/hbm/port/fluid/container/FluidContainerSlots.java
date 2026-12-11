package com.hbm.port.fluid.container;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Port of the standard {@code FluidLoaderStandard} slot handlers as used by
 * {@code FluidTank.loadTank}/{@code unloadTank}.
 *
 * <p>The barrel and the machine fluid tank call these with slots 2/3 (filled container in,
 * emptied container out) and 4/5 (empty container in, filled container out), exactly like
 * {@code TileEntityBarrel.updateEntity}. One item is processed per tick; the input stack is
 * shrunk by one and the output is either placed into an empty slot or merged into a matching
 * stack whose count is below its maximum. A non-zero tank pressure disables the handler, and a
 * transfer that would exceed the tank capacity is not split. A custom display name is copied from
 * the input to the output like the original.</p>
 *
 * <p>These methods mutate the stack list directly; the caller is responsible for marking the
 * block entity changed when they return {@code true}.</p>
 */
public final class FluidContainerSlots {
    private FluidContainerSlots() { }

    /** {@code FluidTank.loadTank(in, out, slots)}: drains a filled container into the tank. */
    public static boolean drainInto(HbmFluidTank tank, List<ItemStack> slots, int in, int out) {
        ItemStack input = slots.get(in);
        if (input.isEmpty()) return false;
        if (tank.getPressure() != 0) return false;

        HbmFluid type = tank.getTankType();
        int amount = FluidContainerRegistry.getFluidContent(input, type);
        if (amount <= 0 || tank.getFill() + amount > tank.getMaxFill()) return false;

        ItemStack empty = FluidContainerRegistry.getEmptyContainer(input);
        ItemStack output = slots.get(out);
        Component name = input.hasCustomHoverName() ? input.getHoverName() : null;

        if (output.isEmpty()) {
            tank.setFill(tank.getFill() + amount);
            if (empty != null && !empty.isEmpty()) {
                if (name != null) empty.setHoverName(name);
                slots.set(out, empty);
            }
            shrink(slots, in);
            return true;
        }

        if (output.getCount() < output.getMaxStackSize() && (empty == null || ItemStack.isSameItemSameTags(output, empty))) {
            tank.setFill(tank.getFill() + amount);
            shrink(slots, in);
            if (empty != null) {
                output.grow(1);
                if (name != null) output.setHoverName(name);
                slots.set(out, output);
            }
            return true;
        }
        return false;
    }

    /** {@code FluidTank.unloadTank(in, out, slots)}: fills an empty container from the tank. */
    public static boolean fillFrom(HbmFluidTank tank, List<ItemStack> slots, int in, int out) {
        ItemStack input = slots.get(in);
        if (input.isEmpty()) return false;
        if (tank.getPressure() != 0) return false;

        HbmFluid type = tank.getTankType();
        ItemStack full = FluidContainerRegistry.getFullContainer(input, type);
        if (full == null || full.isEmpty()) return false;
        int amount = FluidContainerRegistry.getFluidContent(full, type);
        if (amount <= 0 || tank.getFill() < amount) return false;

        ItemStack output = slots.get(out);
        Component name = input.hasCustomHoverName() ? input.getHoverName() : null;

        if (output.isEmpty()) {
            tank.setFill(tank.getFill() - amount);
            if (name != null) full.setHoverName(name);
            slots.set(out, full);
            shrink(slots, in);
            return true;
        }

        if (ItemStack.isSameItemSameTags(output, full) && output.getCount() < output.getMaxStackSize()) {
            tank.setFill(tank.getFill() - amount);
            shrink(slots, in);
            output.grow(1);
            if (name != null) output.setHoverName(name);
            slots.set(out, output);
            return true;
        }
        return false;
    }

    private static void shrink(List<ItemStack> slots, int slot) {
        ItemStack stack = slots.get(slot);
        stack.shrink(1);
        if (stack.isEmpty()) slots.set(slot, ItemStack.EMPTY);
    }
}
