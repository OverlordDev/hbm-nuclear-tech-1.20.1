package com.hbm.port.api.fluid.trait;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.HashMap;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Coolable}: what a fluid cools down to, in which
 * amounts and how much heat that releases, plus the efficiency per cooling machine type.
 *
 * <p>Fields and their names are the original ones ({@code coolsTo}, {@code amountReq},
 * {@code amountProduced}, {@code heatEnergy}) because the turbine reads them directly. The
 * original tooltip and JSON config methods are omitted.</p>
 */
public class FT_Coolable extends FluidTrait {
    protected HashMap<CoolingType, Double> efficiency = new HashMap<>();

    public HbmFluid coolsTo;
    public int amountReq;
    public int amountProduced;
    public int heatEnergy;

    public FT_Coolable(HbmFluid type, int req, int prod, int heat) {
        this.coolsTo = type;
        this.amountReq = req;
        this.amountProduced = prod;
        this.heatEnergy = heat;
    }

    public FT_Coolable setEff(CoolingType type, double eff) {
        this.efficiency.put(type, eff);
        return this;
    }

    public double getEfficiency(CoolingType type) {
        Double eff = this.efficiency.get(type);
        return eff != null ? eff : 0.0D;
    }

    /** {@code FT_Coolable.CoolingType}, values and declaration order unchanged. */
    public enum CoolingType {
        TURBINE,
        HEATEXCHANGER
    }
}
