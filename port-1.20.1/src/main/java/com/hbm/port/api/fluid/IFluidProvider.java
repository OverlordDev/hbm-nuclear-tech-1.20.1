package com.hbm.port.api.fluid;

/** Port of {@code api.hbm.fluidmk2.IFluidProviderMK2}. */
public interface IFluidProvider extends IFluidUser {
    /** Removes the given amount of fluid at the given pressure; {@code type} is this net's type. */
    void useUpFluid(HbmFluid type, int pressure, long amount);

    default long getProviderSpeed(HbmFluid type, int pressure) {
        return 1_000_000_000L;
    }

    long getFluidAvailable(HbmFluid type, int pressure);

    default int[] getProvidingPressureRange(HbmFluid type) {
        return DEFAULT_PRESSURE_RANGE;
    }
}
