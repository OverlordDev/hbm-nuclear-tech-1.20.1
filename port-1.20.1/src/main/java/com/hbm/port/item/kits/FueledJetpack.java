package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import net.minecraft.world.item.ItemStack;

/** Port of the {@code IFillableItem} surface of the original jetpack items. */
public interface FueledJetpack {
    boolean acceptsFluid(HbmFluid fluid, ItemStack stack);

    /** Returns the amount of fluid that did not fit, like the original {@code tryFill}. */
    int tryFill(HbmFluid fluid, int amount, ItemStack stack);

    /** Fuel in micro-buckets, stored in the original {@code fuel} integer tag. */
    int getFuel(ItemStack stack);

    void setFuel(ItemStack stack, int fuel);

    /** Maximum fuel in micro-buckets. */
    int getMaxFuel(ItemStack stack);
}
