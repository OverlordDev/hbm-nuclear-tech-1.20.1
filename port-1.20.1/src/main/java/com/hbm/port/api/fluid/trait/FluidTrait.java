package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FluidTrait}.
 *
 * <p>In 1.7.10 the base class also carried tooltip hooks ({@code addInfo},
 * {@code addInfoHidden}), fluid-release side effects ({@code onFluidRelease}), JSON
 * (de)serialization for the config-driven trait overrides and a trait-name registry. None of
 * that is needed here: traits are static data attached to
 * {@link com.hbm.port.api.fluid.HbmFluid} by {@link com.hbm.port.api.fluid.HbmFluids}, lookups
 * are class keys, and pollution/radiation world effects are deliberately out of scope for this
 * slice (their trait classes still carry the original data values).</p>
 */
public abstract class FluidTrait {
}
