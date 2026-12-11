package com.hbm.port.api.energy;

/** Port of api.hbm.energymk2.IEnergyProviderMK2. */
public interface IEnergyProvider extends IEnergyHandler {
    /** Original subtracts without sanity checking; the net only calls this with clamped amounts. */
    default void usePower(long power) {
        setPower(getPower() - power);
    }

    default long getProviderSpeed() {
        return getMaxPower();
    }
}
