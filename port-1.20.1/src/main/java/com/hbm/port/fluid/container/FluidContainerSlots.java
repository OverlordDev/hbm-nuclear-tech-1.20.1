package com.hbm.port.fluid.container;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFillableItem;
import com.hbm.port.item.kits.InfiniteFluidItem;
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

    /**
     * {@code FluidTank.loadTank(in, out, slots)}: drains a filled container into the tank. The handlers run in the
     * original order: the standard containers first, then {@link IFillableItem}s (see {@link #emptyFillable}).
     */
    public static boolean drainInto(HbmFluidTank tank, List<ItemStack> slots, int in, int out) {
        ItemStack input = slots.get(in);
        if (input.isEmpty()) return false;
        boolean infiniteBarrel = input.getItem() instanceof InfiniteFluidItem infinite && infinite.ignoresPressure();
        if (!infiniteBarrel && tank.getPressure() != 0) return false;
        if (standardDrain(tank, slots, in, out)) return true;
        int before = tank.getFill();
        if (emptyFillable(input, tank)) return true;
        if (input.getItem() instanceof IFillableItem) return false;
        emptyInfinite(input, tank);
        return tank.getFill() > before;
    }

    private static final java.util.Random RANDOM = new java.util.Random();

    /**
     * {@code FluidLoaderInfinite.emptyItem}: an infinite item adds its amount to the tank every call (once in
     * {@code chance} calls); an item with a fluid only feeds a tank of that fluid, the barrel feeds any set tank.
     */
    private static boolean emptyInfinite(ItemStack stack, HbmFluidTank tank) {
        if (!(stack.getItem() instanceof InfiniteFluidItem item) || tank.getTankType().isNone()) return false;
        if (item.type() != null && tank.getTankType() != item.type()) return false;
        if (item.chance() <= 1 || RANDOM.nextInt(item.chance()) == 0) tank.setFill(Math.min(tank.getFill() + item.amount(), tank.getMaxFill()));
        return true;
    }

    /** {@code FluidLoaderInfinite.fillItem}: an infinite item swallows its amount from the tank (a pressurised tank only for the barrel). */
    private static boolean fillInfinite(ItemStack stack, HbmFluidTank tank) {
        if (!(stack.getItem() instanceof InfiniteFluidItem item) || !item.allowPressure(tank.getPressure())) return false;
        if (item.type() != null && tank.getTankType() != item.type()) return false;
        if (item.chance() <= 1 || RANDOM.nextInt(item.chance()) == 0) tank.setFill(Math.max(tank.getFill() - item.amount(), 0));
        return true;
    }

    /**
     * {@code FluidLoaderFillableItem.empty}: the item gives its fluid to the tank in place. Unlike the standard handler
     * it ignores the tank pressure. Returns whether the tank gained fluid.
     */
    private static boolean emptyFillable(ItemStack stack, HbmFluidTank tank) {
        if (!(stack.getItem() instanceof IFillableItem fillable)) return false;
        HbmFluid type = tank.getTankType();
        int before = tank.getFill();
        if (fillable.providesFluid(type, stack)) {
            tank.setFill(tank.getFill() + fillable.tryEmpty(type, tank.getMaxFill() - tank.getFill(), stack));
        }
        return tank.getFill() > before;
    }

    /**
     * {@code FluidLoaderFillableItem.fill}: the tank pours into the item in place (a pressurised tank does not). An item
     * that destroys itself while filling (a pipette taking acid) leaves its slot empty. Returns whether the tank lost fluid.
     */
    private static boolean fillFillable(List<ItemStack> slots, int in, HbmFluidTank tank) {
        ItemStack stack = slots.get(in);
        if (tank.getPressure() != 0 || !(stack.getItem() instanceof IFillableItem fillable)) return false;
        HbmFluid type = tank.getTankType();
        int before = tank.getFill();
        if (fillable.acceptsFluid(type, stack)) tank.setFill(fillable.tryFill(type, tank.getFill(), stack));
        if (stack.isEmpty()) slots.set(in, ItemStack.EMPTY);
        return tank.getFill() < before;
    }

    /** Whether the stack can feed {@code type} into a tank: a full standard container or a fillable item holding it. */
    public static boolean canDrain(ItemStack stack, HbmFluid type) {
        if (FluidContainerRegistry.getFluidContent(stack, type) > 0) return true;
        if (stack.getItem() instanceof InfiniteFluidItem infinite) return !type.isNone() && (infinite.type() == null || infinite.type() == type);
        return stack.getItem() instanceof IFillableItem fillable && fillable.providesFluid(type, stack);
    }

    /** Whether the stack can take {@code type} out of a tank: an empty standard container or a fillable item that accepts it. */
    public static boolean canFill(ItemStack stack, HbmFluid type) {
        ItemStack full = FluidContainerRegistry.getFullContainer(stack, type);
        if (full != null && !full.isEmpty()) return true;
        if (stack.getItem() instanceof InfiniteFluidItem infinite) return infinite.type() == null || infinite.type() == type;
        return stack.getItem() instanceof IFillableItem fillable && fillable.acceptsFluid(type, stack);
    }

    private static boolean standardDrain(HbmFluidTank tank, List<ItemStack> slots, int in, int out) {
        ItemStack input = slots.get(in);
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

    /** {@code FluidTank.unloadTank(in, out, slots)}: fills an empty container from the tank, then tries fillable items. */
    public static boolean fillFrom(HbmFluidTank tank, List<ItemStack> slots, int in, int out) {
        ItemStack input = slots.get(in);
        if (input.isEmpty()) return false;
        if (standardFill(tank, slots, in, out)) return true;
        int before = tank.getFill();
        if (fillFillable(slots, in, tank)) return true;
        if (input.getItem() instanceof IFillableItem) return false;
        fillInfinite(input, tank);
        return tank.getFill() < before;
    }

    private static boolean standardFill(HbmFluidTank tank, List<ItemStack> slots, int in, int out) {
        ItemStack input = slots.get(in);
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
