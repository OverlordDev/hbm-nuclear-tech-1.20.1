package com.hbm.port.fluid.container;

import com.hbm.port.api.fluid.HbmFluid;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.FluidContainer}: one (full stack, empty stack, fluid, amount)
 * tuple of the container registry.
 *
 * <p>1.7.10 identified the subtype through the item damage value, so {@code isItemEqual} was
 * enough. In the port the fluid lives in the stack NBT (see {@link FluidContainerItem}), so the
 * match compares the item and, for a typed prototype, the {@code Fluid} tag. Vanilla prototypes
 * without that tag compare the whole stack tag, which keeps a water bucket and a water bottle
 * apart while still ignoring stack size.</p>
 *
 * <p>Field names are the original ones; {@link #content} is the amount in mB, not the item
 * count.</p>
 */
public final class FluidContainer {
    /** The full container, e.g. a FLUE-filled universal fluid tank. */
    public final ItemStack fullContainer;
    /** The empty container, e.g. an empty universal fluid tank. May be null, like the original. */
    public final ItemStack emptyContainer;
    /** The fluid in the container. */
    public final HbmFluid type;
    /** The amount stored in mB. */
    public final int content;

    public FluidContainer(ItemStack full, ItemStack empty, HbmFluid type, int amount) {
        this.fullContainer = full;
        this.emptyContainer = empty;
        this.type = type;
        this.content = amount;
    }

    public boolean matchesFull(ItemStack stack) {
        return matches(this.fullContainer, stack);
    }

    public boolean matchesEmpty(ItemStack stack) {
        return matches(this.emptyContainer, stack);
    }

    /** {@code isItemEqual}, extended with the fluid tag of the port's NBT subtypes. */
    private static boolean matches(ItemStack prototype, ItemStack stack) {
        if (prototype == null || prototype.isEmpty() || stack.isEmpty()) return false;
        if (!ItemStack.isSameItem(prototype, stack)) return false;
        if (!prototype.hasTag()) return true;
        if (prototype.getItem() instanceof FluidContainerItem) {
            return FluidContainerItem.getFluid(prototype) == FluidContainerItem.getFluid(stack);
        }
        return ItemStack.isSameItemSameTags(prototype, stack);
    }

    @Override
    public String toString() {
        return "FluidContainer[" + this.type.getName() + ", " + this.content + " mB]";
    }
}
