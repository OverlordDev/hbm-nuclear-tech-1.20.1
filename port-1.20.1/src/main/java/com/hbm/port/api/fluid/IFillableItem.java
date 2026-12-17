package com.hbm.port.api.fluid;

import net.minecraft.world.item.ItemStack;

/**
 * {@code api.hbm.fluidmk2.IFillableItem}: an item that is a small tank of its own. A machine fluid slot with such an item
 * in it fills it from the tank (when it accepts the tank's fluid) or drains it into the tank (when it provides it), the
 * item staying in the slot.
 */
public interface IFillableItem {
    /** Whether {@code type} may be poured into the stack right now. */
    boolean acceptsFluid(HbmFluid type, ItemStack stack);

    /** Fills the stack and returns the amount that did not fit. */
    int tryFill(HbmFluid type, int amount, ItemStack stack);

    /** Whether the stack currently holds {@code type}. */
    boolean providesFluid(HbmFluid type, ItemStack stack);

    /** Takes up to {@code amount} out of the stack and returns what was taken. */
    int tryEmpty(HbmFluid type, int amount, ItemStack stack);
}
