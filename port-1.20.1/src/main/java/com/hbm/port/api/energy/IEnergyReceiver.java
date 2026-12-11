package com.hbm.port.api.energy;

/** Port of api.hbm.energymk2.IEnergyReceiverMK2. */
public interface IEnergyReceiver extends IEnergyHandler {
    enum ConnectionPriority {
        LOWEST,
        LOW,
        NORMAL,
        HIGH,
        HIGHEST
    }

    /** Accepts up to the free capacity and returns the overshoot, exactly like the original. */
    default long transferPower(long power) {
        long free = getMaxPower() - getPower();
        long accepted = Math.min(power, Math.max(free, 0));
        setPower(getPower() + accepted);
        return power - accepted;
    }

    default long getReceiverSpeed() {
        return getMaxPower();
    }

    default ConnectionPriority getPriority() {
        return ConnectionPriority.NORMAL;
    }
}
