package com.hbm.port.api.fluid.trait;

import java.util.HashMap;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Polluting}: how much of which pollutant a fluid
 * emits when spilled ({@code releaseMap}) and when burned ({@code burnMap}), in the original
 * units per mB.
 *
 * <p>The public map fields, {@link #release}, {@link #burn} and their names are unchanged. The
 * original {@code onFluidRelease} incremented the world pollution through
 * {@code PollutionHandler.incrementPollution}; that effect now lives in
 * {@link FluidTrait#onRelease}, which the ported gas flare and fluid machines call.</p>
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
