package com.hbm.port.api.fluid;

import com.hbm.port.api.fluid.trait.FluidTrait;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Port of {@code com.hbm.inventory.fluid.FluidType}, reduced to the data the fluid network needs:
 * a stable numeric id, the internal name, the approximate colour, the temperature, the acid flag
 * and the trait map.
 *
 * <p>The 1.7.10 class registered every instance into a global registry from its own constructor;
 * here the registry lives in {@link HbmFluids}. Instances are therefore only created by that class
 * and ids are assigned in declaration order, which keeps ids stable across runs.</p>
 *
 * <p>Traits are keyed by their exact class, like the original {@code HashMap<Class, FluidTrait>};
 * {@link #hasTrait(Class)} and {@link #getTrait(Class)} use the same lookup. The original
 * {@code addTraits(FluidTrait...)} is kept next to the singular {@link #addTrait(FluidTrait)}
 * required by the port API.</p>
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
    private final Map<Class<? extends FluidTrait>, FluidTrait> traits = new HashMap<>();
    private boolean acid;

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

    /** {@code FluidType.addTraits}: stores the trait under its exact class. */
    public HbmFluid addTrait(FluidTrait trait) {
        this.traits.put(trait.getClass(), trait);
        return this;
    }

    /** {@code FluidType.addTraits(FluidTrait...)}. */
    public HbmFluid addTraits(FluidTrait... traits) {
        for (FluidTrait trait : traits) this.addTrait(trait);
        return this;
    }

    /**
     * The {@code EnumSymbol.ACID} bit of the original {@code FluidType}. The other symbol bits
     * (pressure, flammability, reactivity) have no consumer in the port yet, so only the acid flag
     * is carried.
     */
    public boolean isAcid() {
        return this.acid;
    }

    /** Marks the fluid as corrosive/acidic, the original {@code EnumSymbol.ACID} argument. */
    public HbmFluid withAcid() {
        this.acid = true;
        return this;
    }

    /** {@code FluidType.hasTrait}. */
    public boolean hasTrait(Class<? extends FluidTrait> trait) {
        return this.traits.containsKey(trait);
    }

    /** {@code FluidType.getTrait}; {@code null} when the fluid does not have that trait. */
    @SuppressWarnings("unchecked")
    public <T extends FluidTrait> T getTrait(Class<? extends T> trait) {
        return (T) this.traits.get(trait);
    }

    /** All traits of this fluid, for data audits and tooltips. */
    public Collection<FluidTrait> getTraits() {
        return Collections.unmodifiableCollection(this.traits.values());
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
