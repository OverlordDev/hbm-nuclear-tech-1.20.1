package com.hbm.port.api.fluid.trait;

import java.util.HashMap;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Polluting}: how much of which pollutant a fluid
 * emits when spilled ({@code releaseMap}) and when burned ({@code burnMap}), in the original
 * units per mB.
 *
 * <p>The public map fields, {@link #release}, {@link #burn} and their names are unchanged. The
 * original {@code onFluidRelease} incremented the world pollution; pollution world effects are
 * out of scope for this slice, so the trait only carries the data that a future gas flare or
 * spill handler will consume.</p>
 */
public class FT_Polluting extends FluidTrait {
    public HashMap<PollutionType, Float> releaseMap = new HashMap<>();
    public HashMap<PollutionType, Float> burnMap = new HashMap<>();

    public FT_Polluting release(PollutionType type, float amount) {
        this.releaseMap.put(type, amount);
        return this;
    }

    public FT_Polluting burn(PollutionType type, float amount) {
        this.burnMap.put(type, amount);
        return this;
    }
}
