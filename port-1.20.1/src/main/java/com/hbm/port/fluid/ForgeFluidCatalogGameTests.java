package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Every catalog fluid has a Forge identifier {@code hbm:<name>} with source, flowing and type. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ForgeFluidCatalogGameTests {
    @GameTest(template = "empty")
    public static void everyCatalogFluidHasAForgeIdentifier(GameTestHelper h) {
        int count = 0;
        for (HbmFluid fluid : com.hbm.port.api.fluid.HbmFluids.all()) {
            if (fluid.isNone()) continue;
            String name = fluid.getName().toLowerCase(Locale.ROOT);
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, name);
            Fluid source = ForgeRegistries.FLUIDS.getValue(id);
            Fluid flowing = ForgeRegistries.FLUIDS.getValue(new ResourceLocation(HbmPort.MOD_ID, "flowing_" + name));
            FluidType type = ForgeRegistries.FLUID_TYPES.get().getValue(id);
            if (source == null || flowing == null || type == null) {
                h.fail("Missing Forge identifier for " + fluid.getName());
                return;
            }
            if (!(source instanceof ForgeFlowingFluid.Source) || !(flowing instanceof ForgeFlowingFluid.Flowing)) {
                h.fail("Wrong Forge fluid classes for " + fluid.getName());
                return;
            }
            if (source.getFluidType() != type || flowing.getFluidType() != type) {
                h.fail("Fluid type mismatch for " + fluid.getName());
                return;
            }
            if (HbmFluids.source(fluid) != source || HbmFluids.flowing(fluid) != flowing
                    || HbmFluids.fluidType(fluid) != type) {
                h.fail("Catalog lookup mismatch for " + fluid.getName());
                return;
            }
            count++;
        }
        if (count != com.hbm.port.api.fluid.HbmFluids.all().size() - 1) {
            h.fail("Registered " + count + " Forge fluids, expected one per catalog entry except NONE");
            return;
        }
        h.succeed();
    }
}
