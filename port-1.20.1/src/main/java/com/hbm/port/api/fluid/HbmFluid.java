package com.hbm.port.api.fluid;

import java.util.Locale;

/**
 * Port of {@code com.hbm.inventory.fluid.FluidType}, reduced to the data the fluid network needs:
 * a stable numeric id, the internal name, the approximate colour and the temperature.
 *
 * <p>The 1.7.10 class registered every instance into a global registry from its own constructor;
 * here the registry lives in {@link HbmFluids}. Instances are therefore only created by that class
 * and ids are assigned in declaration order, which keeps ids stable across runs.</p>
 *
 * <p>Forge's own {@code net.minecraftforge.fluids.Fluid} is deliberately a separate layer (see
 * {@code com.hbm.port.fluid.HbmFluids}); this class is the identity used by the typed UNINOS fluid
 * network and by tank contents, not a Forge fluid registration.</p>
 */
public final class HbmFluid {
    /** {@code FluidType.ROOM_TEMPERATURE}. */
    public static final int ROOM_TEMPERATURE = 20;

    private final int id;
    private final String name;
    private final int color;
    private final int temperature;

    HbmFluid(int id, String name, int color, int temperature) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.temperature = temperature;
    }

    public int getId() {
        return this.id;
    }

    /** The unique internal name, e.g. {@code FLUE}. */
    public String getName() {
        return this.name;
    }

    public int getColor() {
        return this.color;
    }

    public int getTemperature() {
        return this.temperature;
    }

    /** {@code FluidType.getUnlocalizedName()}. */
    public String getUnlocalizedName() {
        return "hbmfluid." + this.name.toLowerCase(Locale.US);
    }

    /** {@code Fluids.NONE}: the disabled type that no network is ever built for. */
    public boolean isNone() {
        return this == HbmFluids.NONE;
    }

    @Override
    public String toString() {
        return this.name;
    }
}
