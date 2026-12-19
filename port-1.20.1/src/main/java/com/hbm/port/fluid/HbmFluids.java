package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous_ART;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Forge identifiers of the HBM fluids. Every catalog entry of
 * {@link com.hbm.port.api.fluid.HbmFluids} is registered here as {@code hbm:<name>} plus
 * {@code hbm:flowing_<name>} with a matching {@code FluidType} of the same name, so external
 * pipes, commands and other mods can address every original fluid by id. The internal UNINOS
 * network still uses the catalog identity.
 *
 * <p>The two original explicit entries, {@code airblast} and {@code flue}, keep their fields
 * because the blast furnace refers to them directly; the catalog loop skips them.</p>
 */
public final class HbmFluids {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, HbmPort.MOD_ID);
    public static final RegistryObject<FluidType> AIRBLAST_TYPE = TYPES.register("airblast", () -> gas("airblast", 1473));
    public static final RegistryObject<FluidType> FLUE_TYPE = TYPES.register("flue", () -> gas("flue", 293));
    public static final RegistryObject<Fluid> AIRBLAST = FLUIDS.register("airblast", () -> new ForgeFlowingFluid.Source(airProperties()));
    public static final RegistryObject<Fluid> FLOWING_AIRBLAST = FLUIDS.register("flowing_airblast", () -> new ForgeFlowingFluid.Flowing(airProperties()));
    public static final RegistryObject<Fluid> FLUE = FLUIDS.register("flue", () -> new ForgeFlowingFluid.Source(flueProperties()));
    public static final RegistryObject<Fluid> FLOWING_FLUE = FLUIDS.register("flowing_flue", () -> new ForgeFlowingFluid.Flowing(flueProperties()));

    private static final Map<HbmFluid, RegistryObject<FluidType>> TYPE = new LinkedHashMap<>();
    private static final Map<HbmFluid, RegistryObject<Fluid>> SOURCE = new LinkedHashMap<>();
    private static final Map<HbmFluid, RegistryObject<Fluid>> FLOWING = new LinkedHashMap<>();

    static {
        // The two explicit entries above are part of the same catalog mapping.
        TYPE.put(com.hbm.port.api.fluid.HbmFluids.AIRBLAST, AIRBLAST_TYPE);
        SOURCE.put(com.hbm.port.api.fluid.HbmFluids.AIRBLAST, AIRBLAST);
        FLOWING.put(com.hbm.port.api.fluid.HbmFluids.AIRBLAST, FLOWING_AIRBLAST);
        TYPE.put(com.hbm.port.api.fluid.HbmFluids.FLUE, FLUE_TYPE);
        SOURCE.put(com.hbm.port.api.fluid.HbmFluids.FLUE, FLUE);
        FLOWING.put(com.hbm.port.api.fluid.HbmFluids.FLUE, FLOWING_FLUE);
        for (HbmFluid fluid : com.hbm.port.api.fluid.HbmFluids.all()) {
            if (fluid.isNone()) continue;
            String name = fluid.getName().toLowerCase(Locale.ROOT);
            if (name.equals("airblast") || name.equals("flue")) continue;
            TYPE.put(fluid, TYPES.register(name, () -> type(fluid)));
            FLOWING.put(fluid, FLUIDS.register("flowing_" + name, () -> new ForgeFlowingFluid.Flowing(properties(fluid))));
            SOURCE.put(fluid, FLUIDS.register(name, () -> new ForgeFlowingFluid.Source(properties(fluid))));
        }
    }

    private HbmFluids() { }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    /** Forge fluid type of a catalog fluid, or {@code null} for NONE and unregistered entries. */
    public static FluidType fluidType(HbmFluid fluid) {
        RegistryObject<FluidType> object = TYPE.get(fluid);
        return object == null ? null : object.get();
    }

    /** Still (source) Forge fluid of a catalog fluid, or {@code null}. */
    public static Fluid source(HbmFluid fluid) {
        RegistryObject<Fluid> object = SOURCE.get(fluid);
        return object == null ? null : object.get();
    }

    /** Flowing Forge fluid of a catalog fluid, or {@code null}. */
    public static Fluid flowing(HbmFluid fluid) {
        RegistryObject<Fluid> object = FLOWING.get(fluid);
        return object == null ? null : object.get();
    }

    private static ForgeFlowingFluid.Properties airProperties() {
        return new ForgeFlowingFluid.Properties(AIRBLAST_TYPE, AIRBLAST, FLOWING_AIRBLAST);
    }

    private static ForgeFlowingFluid.Properties flueProperties() {
        return new ForgeFlowingFluid.Properties(FLUE_TYPE, FLUE, FLOWING_FLUE);
    }

    private static ForgeFlowingFluid.Properties properties(HbmFluid fluid) {
        return new ForgeFlowingFluid.Properties(TYPE.get(fluid), SOURCE.get(fluid), FLOWING.get(fluid));
    }

    private static FluidType gas(String name, int kelvin) {
        return new FluidType(FluidType.Properties.create().descriptionId("fluid.hbm." + name).density(-1).viscosity(100)
                .temperature(kelvin).canDrown(false).canSwim(false).canPushEntity(false)) {
            @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    private final ResourceLocation texture = new ResourceLocation("hbm", "fluid/" + name);
                    @Override public ResourceLocation getStillTexture() { return texture; }
                    @Override public ResourceLocation getFlowingTexture() { return texture; }
                });
            }
        };
    }

    /** Forge type of one catalog fluid: gas flags from its traits, colour texture from the GUI sprite. */
    private static FluidType type(HbmFluid fluid) {
        String name = fluid.getName().toLowerCase(Locale.ROOT);
        boolean gas = fluid.hasTrait(FT_Gaseous.class) || fluid.hasTrait(FT_Gaseous_ART.class);
        FluidType.Properties properties = FluidType.Properties.create()
                .descriptionId("fluid.hbm." + name)
                .density(gas ? -1 : 1000)
                .viscosity(fluid.hasTrait(FT_Viscous.class) ? 2000 : (gas ? 100 : 1000))
                .temperature(Math.max(1, Math.round(fluid.getTemperature() + 273.15F)))
                .canDrown(!gas).canSwim(!gas).canPushEntity(!gas);
        return new FluidType(properties) {
            @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    private final ResourceLocation texture = new ResourceLocation(HbmPort.MOD_ID, "gui/fluids/" + name);
                    @Override public ResourceLocation getStillTexture() { return texture; }
                    @Override public ResourceLocation getFlowingTexture() { return texture; }
                });
            }
        };
    }
}
