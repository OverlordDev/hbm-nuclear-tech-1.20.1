package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_PWRModerator}: the flux multiplier of a PWR
 * moderator fluid. HEAVYWATER 1.25, MUG 1.15, THORIUM_SALT 2.5 and LEAD 0.75 carry it, exactly like
 * the original; the controller reads it by class, so any other fluid keeps a neutral 1.0.
 */
public class FT_PWRModerator extends FluidTrait {
    private final double multiplier;

    public FT_PWRModerator(double multiplier) {
        this.multiplier = multiplier;
    }

    public double getMultiplier() {
        return this.multiplier;
    }
}
