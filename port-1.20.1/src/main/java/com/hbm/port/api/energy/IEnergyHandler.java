package com.hbm.port.api.energy;

/** Port of api.hbm.energymk2.IEnergyHandlerMK2; all energy values are long, like the original. */
public interface IEnergyHandler extends IEnergyConnector {
    long getPower();

    void setPower(long power);

    long getMaxPower();

    /** Port of ILoadedTile; unloaded handlers are pruned from the network. */
    boolean isLoaded();
}
