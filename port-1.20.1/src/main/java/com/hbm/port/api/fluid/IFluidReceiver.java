package com.hbm.port.api.fluid;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;

/** Port of {@code api.hbm.fluidmk2.IFluidReceiverMK2}. */
public interface IFluidReceiver extends IFluidUser {
    /** Sends fluid of the desired type and pressure to the receiver, returns the remainder. */
    long transferFluid(HbmFluid type, int pressure, long amount);

    default long getReceiverSpeed(HbmFluid type, int pressure) {
        return 1_000_000_000L;
    }

    long getDemand(HbmFluid type, int pressure);

    default int[] getReceivingPressureRange(HbmFluid type) {
        return DEFAULT_PRESSURE_RANGE;
    }

    /** Reuses the energy receiver priority enum, exactly like the original. */
    default ConnectionPriority getFluidPriority() {
        return ConnectionPriority.NORMAL;
    }
}
