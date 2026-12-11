package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Flammable}.
 *
 * <p>How much heat energy 1,000 mB of the fluid hold. The original tooltip rendering is
 * omitted; the value is what machines such as the gas flare consume.</p>
 */
public class FT_Flammable extends FluidTrait {
    private long energy;

    public FT_Flammable() { }

    public FT_Flammable(long energy) {
        this.energy = energy;
    }

    public long getHeatEnergy() {
        return this.energy;
    }
}
