package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import net.minecraft.world.item.ItemStack;

/** Port of the {@code IFillableItem} surface of the original jetpack items. */
public interface FueledJetpack extends com.hbm.port.api.fluid.IFillableItem {
    boolean acceptsFluid(HbmFluid fluid, ItemStack stack);

    /** Returns the amount of fluid that did not fit, like the original {@code tryFill}. */
    int tryFill(HbmFluid fluid, int amount, ItemStack stack);

    /** {@code JetpackFueledBase.providesFluid}: a jetpack never gives its fuel back. */
    @Override
    default boolean providesFluid(HbmFluid fluid, ItemStack stack) {
        return false;
    }

    @Override
    default int tryEmpty(HbmFluid fluid, int amount, ItemStack stack) {
        return 0;
    }

    /** Fuel in micro-buckets, stored in the original {@code fuel} integer tag. */
    int getFuel(ItemStack stack);

    void setFuel(ItemStack stack, int fuel);

    /** Maximum fuel in micro-buckets. */
    int getMaxFuel(ItemStack stack);
}
