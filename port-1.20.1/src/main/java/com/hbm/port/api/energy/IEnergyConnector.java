package com.hbm.port.api.energy;

import net.minecraft.core.Direction;

/** Port of api.hbm.energymk2.IEnergyConnectorMK2. */
public interface IEnergyConnector {
    default boolean canConnect(Direction side) {
        return side != null;
    }
}
