package com.hbm.port.api.fluid;

import com.hbm.port.fluid.HbmFluidTank;

/**
 * Port of {@code api.hbm.fluidmk2.IFluidUserMK2}: a tile that owns tanks and can participate in a
 * typed fluid network. Pressure is the network bucket (0..{@link #HIGHEST_VALID_PRESSURE}).
 *
 * <p>{@code ILoadedTile} is folded into {@link #isLoaded()}; the original also prunes invalid tile
 * entities, which in 1.20.1 is covered by {@code BlockEntity#isRemoved()} on the implementation
 * side.</p>
 */
public interface IFluidUser extends IFluidConnector {
    int HIGHEST_VALID_PRESSURE = 5;
    int[] DEFAULT_PRESSURE_RANGE = {0, 0};

    HbmFluidTank[] getAllTanks();

    /** Port of {@code ILoadedTile.isLoaded()}; unloaded handlers are pruned from the net. */
    default boolean isLoaded() {
        return true;
    }
}
