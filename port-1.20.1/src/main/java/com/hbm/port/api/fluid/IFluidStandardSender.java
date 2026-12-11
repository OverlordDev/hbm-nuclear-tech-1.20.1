package com.hbm.port.api.fluid;

import com.hbm.port.fluid.HbmFluidTank;

/**
 * Port of {@code api.hbm.fluidmk2.IFluidStandardSenderMK2}: provider defaults that read and drain
 * the tanks returned by {@link #getSendingTanks()}.
 *
 * <p>The multi-tank rounding is unchanged: with several matching tanks the amount is first split
 * evenly, the remainder is then filled up tank by tank.</p>
 */
public interface IFluidStandardSender extends IFluidProvider {
    HbmFluidTank[] getSendingTanks();

    @Override
    default long getFluidAvailable(HbmFluid type, int pressure) {
        long amount = 0;
        for (HbmFluidTank tank : getSendingTanks()) {
            if (tank.getTankType() == type && tank.getPressure() == pressure) amount += tank.getFill();
        }
        return amount;
    }

    @Override
    default void useUpFluid(HbmFluid type, int pressure, long amount) {
        int tanks = 0;
        for (HbmFluidTank tank : getSendingTanks()) {
            if (tank.getTankType() == type && tank.getPressure() == pressure) tanks++;
        }
        if (tanks > 1) {
            int firstRound = (int) Math.floor((double) amount / (double) tanks);
            for (HbmFluidTank tank : getSendingTanks()) {
                if (tank.getTankType() == type && tank.getPressure() == pressure) {
                    int toRem = Math.min(firstRound, tank.getFill());
                    tank.setFill(tank.getFill() - toRem);
                    amount -= toRem;
                }
            }
        }
        if (amount > 0) for (HbmFluidTank tank : getSendingTanks()) {
            if (tank.getTankType() == type && tank.getPressure() == pressure) {
                int toRem = (int) Math.min(amount, tank.getFill());
                tank.setFill(tank.getFill() - toRem);
                amount -= toRem;
            }
        }
    }

    @Override
    default int[] getProvidingPressureRange(HbmFluid type) {
        int lowest = HIGHEST_VALID_PRESSURE;
        int highest = 0;

        for (HbmFluidTank tank : getSendingTanks()) {
            if (tank.getTankType() == type) {
                if (tank.getPressure() < lowest) lowest = tank.getPressure();
                if (tank.getPressure() > highest) highest = tank.getPressure();
            }
        }

        return lowest <= highest ? new int[] {lowest, highest} : DEFAULT_PRESSURE_RANGE;
    }

    @Override
    default long getProviderSpeed(HbmFluid type, int pressure) {
        return 1_000_000_000L;
    }
}
