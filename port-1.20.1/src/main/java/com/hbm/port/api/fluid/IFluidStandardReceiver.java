package com.hbm.port.api.fluid;

import com.hbm.port.fluid.HbmFluidTank;

/**
 * Port of {@code api.hbm.fluidmk2.IFluidStandardReceiverMK2}: receiver defaults that fill the
 * tanks returned by {@link #getReceivingTanks()}.
 */
public interface IFluidStandardReceiver extends IFluidReceiver {
    HbmFluidTank[] getReceivingTanks();

    @Override
    default long getDemand(HbmFluid type, int pressure) {
        long amount = 0;
        for (HbmFluidTank tank : getReceivingTanks()) {
            if (tank.getTankType() == type && tank.getPressure() == pressure) amount += (tank.getMaxFill() - tank.getFill());
        }
        return amount;
    }

    @Override
    default long transferFluid(HbmFluid type, int pressure, long amount) {
        int tanks = 0;
        for (HbmFluidTank tank : getReceivingTanks()) {
            if (tank.getTankType() == type && tank.getPressure() == pressure) tanks++;
        }
        if (tanks > 1) {
            int firstRound = (int) Math.floor((double) amount / (double) tanks);
            for (HbmFluidTank tank : getReceivingTanks()) {
                if (tank.getTankType() == type && tank.getPressure() == pressure) {
                    int toAdd = Math.min(firstRound, tank.getMaxFill() - tank.getFill());
                    tank.setFill(tank.getFill() + toAdd);
                    amount -= toAdd;
                }
            }
        }
        if (amount > 0) for (HbmFluidTank tank : getReceivingTanks()) {
            if (tank.getTankType() == type && tank.getPressure() == pressure) {
                int toAdd = (int) Math.min(amount, tank.getMaxFill() - tank.getFill());
                tank.setFill(tank.getFill() + toAdd);
                amount -= toAdd;
            }
        }
        return amount;
    }

    @Override
    default int[] getReceivingPressureRange(HbmFluid type) {
        int lowest = HIGHEST_VALID_PRESSURE;
        int highest = 0;

        for (HbmFluidTank tank : getReceivingTanks()) {
            if (tank.getTankType() == type) {
                if (tank.getPressure() < lowest) lowest = tank.getPressure();
                if (tank.getPressure() > highest) highest = tank.getPressure();
            }
        }

        return lowest <= highest ? new int[] {lowest, highest} : DEFAULT_PRESSURE_RANGE;
    }

    @Override
    default long getReceiverSpeed(HbmFluid type, int pressure) {
        return 1_000_000_000L;
    }
}
