package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_PWRModerator}: the flux multiplier of a PWR
 * moderator fluid. No ported fluid carries the trait yet (the original MUG, HEAVYWATER, LEAD and
 * THORIUM_SALT fluids are not ported); the controller reads it exactly like the original, so the
 * multiplier is 1.0 until such a fluid is added.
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
