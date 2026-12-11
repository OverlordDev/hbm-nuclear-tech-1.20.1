package com.hbm.port.api.fluid;

import net.minecraft.core.Direction;

/** Port of {@code api.hbm.fluidmk2.IFluidConnectorMK2}. */
public interface IFluidConnector {
    /**
     * Whether this connector accepts the given fluid on the given side. {@code side} is the side
     * of this block that faces the network, i.e. the opposite of the duct's connection direction.
     */
    default boolean canConnect(HbmFluid type, Direction side) {
        return side != null;
    }
}
