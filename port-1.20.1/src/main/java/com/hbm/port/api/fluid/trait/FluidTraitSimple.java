package com.hbm.port.api.fluid.trait;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FluidTraitSimple}: the value-less marker traits.
 *
 * <p>The original classes only overrode {@code addInfo}/{@code addInfoHidden} to append a
 * coloured tooltip line; this port keeps the marker types without the rendering part.</p>
 */
public class FluidTraitSimple {

    /** Gaseous at room temperature. */
    public static class FT_Gaseous extends FluidTrait { }

    /** Gaseous at room temperature despite being stored cryogenically, e.g. liquid hydrogen. */
    public static class FT_Gaseous_ART extends FluidTrait { }

    public static class FT_Liquid extends FluidTrait { }

    /** Too viscous to be sprayed or turned into a mist. */
    public static class FT_Viscous extends FluidTrait { }

    @Deprecated
    public static class FT_Plasma extends FluidTrait { }

    public static class FT_Amat extends FluidTrait { }

    public static class FT_LeadContainer extends FluidTrait { }

    public static class FT_Delicious extends FluidTrait { }

    public static class FT_Unsiphonable extends FluidTrait { }

    public static class FT_NoID extends FluidTrait { }

    public static class FT_NoContainer extends FluidTrait { }
}
