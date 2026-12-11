package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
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

public final class HbmFluids {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, HbmPort.MOD_ID);
    public static final RegistryObject<FluidType> AIRBLAST_TYPE = TYPES.register("airblast", () -> gas("airblast", 1473));
    public static final RegistryObject<FluidType> FLUE_TYPE = TYPES.register("flue", () -> gas("flue", 293));
    public static final RegistryObject<Fluid> AIRBLAST = FLUIDS.register("airblast", () -> new ForgeFlowingFluid.Source(airProperties()));
    public static final RegistryObject<Fluid> FLOWING_AIRBLAST = FLUIDS.register("flowing_airblast", () -> new ForgeFlowingFluid.Flowing(airProperties()));
    public static final RegistryObject<Fluid> FLUE = FLUIDS.register("flue", () -> new ForgeFlowingFluid.Source(flueProperties()));
    public static final RegistryObject<Fluid> FLOWING_FLUE = FLUIDS.register("flowing_flue", () -> new ForgeFlowingFluid.Flowing(flueProperties()));

    private HbmFluids() { }
    public static void register(IEventBus bus) { TYPES.register(bus); FLUIDS.register(bus); }
    private static ForgeFlowingFluid.Properties airProperties() { return new ForgeFlowingFluid.Properties(AIRBLAST_TYPE, AIRBLAST, FLOWING_AIRBLAST); }
    private static ForgeFlowingFluid.Properties flueProperties() { return new ForgeFlowingFluid.Properties(FLUE_TYPE, FLUE, FLOWING_FLUE); }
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
}
