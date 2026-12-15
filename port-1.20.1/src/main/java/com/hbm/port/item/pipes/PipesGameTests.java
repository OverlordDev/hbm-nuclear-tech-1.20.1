package com.hbm.port.item.pipes;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.material.Components;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the autogen pipe items: registration, tags, tints, models and the unblocked recipes. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PipesGameTests {

    @GameTest(template = "empty", batch = "pipes1")
    public static void itemsTagsAndTints(GameTestHelper helper) {
        for (PipeMaterial material : PipeMaterial.values()) {
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, material.id()));
            if (item == Items.AIR || !new ResourceLocation(HbmPort.MOD_ID, material.id()).equals(BuiltInRegistries.ITEM.getKey(item))) {
                helper.fail("Missing pipe item " + material.id());
                return;
            }
            if (material.registeredHere() && item != PipesRegistration.item(material)) {
                helper.fail("Pipe item does not come from this slice: " + material.id());
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Wrong stack size for " + material.id());
                return;
            }
            if (!new ItemStack(item).is(tag("pipes/" + material.tagName())) || !new ItemStack(item).is(tag("pipes"))) {
                helper.fail("Missing pipe tags for " + material.id());
                return;
            }
            int expectedTint = material.registeredHere() ? material.moltenColor() : 0xFFFFFF;
            if (PipesRegistration.tint(new ItemStack(item), 0) != expectedTint) {
                helper.fail("Wrong tint for " + material.id());
                return;
            }
        }
        if (!checkPalette(helper, PipeMaterial.IRON, 0xFFFFFF, 0x353535, 0xFFA259, "ntmpipeIron")) return;
        if (!checkPalette(helper, PipeMaterial.COPPER, 0xFDCA88, 0x601E0D, 0xC18336, "ntmpipeCopper")) return;
        if (!checkPalette(helper, PipeMaterial.ALUMINIUM, 0xFFFFFF, 0x344550, 0xD0B8EB, "ntmpipeAluminum")) return;
        if (!checkPalette(helper, PipeMaterial.LEAD, 0xA6A6B2, 0x03030F, 0x646470, "ntmpipeLead")) return;
        if (!checkPalette(helper, PipeMaterial.STEEL, 0xAFAFAF, 0x0F0F0F, 0x4A4A4A, "ntmpipeSteel")) return;
        if (!checkPalette(helper, PipeMaterial.DURA, 0x82A59C, 0x06281E, 0x42665C, "ntmpipeDuraSteel")) return;
        if (!checkPalette(helper, PipeMaterial.RUBBER, 0x817F75, 0x0F0D03, 0x4B4A3F, "ntmpipeRubber")) return;
        if (PipesRegistration.creativeItems().size() != 6) {
            helper.fail("Expected 6 creative pipe entries, got " + PipesRegistration.creativeItems().size());
            return;
        }
        for (PipeMaterial material : PipeMaterial.values()) {
            if (material.registeredHere() && !PipesRegistration.creativeItems().contains(PipesRegistration.item(material))) {
                helper.fail("Missing creative entry for " + material.id());
                return;
            }
        }
        if (PipesRegistration.item("pipes_gold") != null || BuiltInRegistries.ITEM.get(id("pipes_gold")) != Items.AIR) {
            helper.fail("Invented gold pipe item");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pipes1")
    public static void modelsAndTextures(GameTestHelper helper) throws IOException {
        if (!isPng("/assets/hbm/textures/item/pipe.png")) {
            helper.fail("Missing or invalid shared pipe texture");
            return;
        }
        for (PipeMaterial material : PipeMaterial.values()) {
            if (!material.registeredHere()) continue;
            String model = readText("/assets/hbm/models/item/" + material.id() + ".json");
            if (model == null || !model.contains("\"layer0\": \"hbm:item/pipe\"")) {
                helper.fail("Wrong item model for " + material.id());
                return;
            }
        }
        if (!isPng("/assets/hbm/textures/item/pipes_steel.png")) {
            helper.fail("Missing existing steel pipe texture");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pipes1")
    public static void assemblyRecipesUnblocked(GameTestHelper helper) {
        if (AssemblyRecipes.all(helper.getLevel()).size() != 211) {
            helper.fail("Expected 211 assembly recipes, got " + AssemblyRecipes.all(helper.getLevel()).size());
            return;
        }
        if (AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size() != 208) {
            helper.fail("Expected 208 plate-pool available recipes, got "
                    + AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size());
            return;
        }
        if (!checkAssembly(helper, "machine_chemical_plant", 200, 100L, "machine_chemical_plant", 8, 2, 16, 2, 2, 1)) return;
        if (!checkAssembly(helper, "machine_purex", 300, 100L, "machine_purex", 4, 8, 4, 1, 4)) return;
        if (!checkAssembly(helper, "machine_supercomputer", 400, 1000L, "machine_supercomputer", 16, 64, 32, 8, 32, 1)) return;
        if (!checkAssembly(helper, "machine_pyrooven", 300, 100L, "machine_pyrooven", 16, 24, 12, 1, 1)) return;
        if (!checkAssembly(helper, "machine_compressor_compact", 200, 100L, "machine_compressor_compact", 8, 4, 4, 2, 4)) return;
        if (!checkAssembly(helper, "machine_ore_slopper", 200, 100L, "machine_ore_slopper", 6, 8, 3, 3, 1)) return;
        if (!checkAssembly(helper, "machine_chemical_factory", 400, 100L, "machine_chemical_factory", 16, 8, 16, 12, 8, 4, 16, 16)) return;
        if (!checkAssembly(helper, "piston_set_desh", 200, 100L, "piston_set_desh", 24, 12, 24, 16, 4)) return;
        if (!checkAssembly(helper, "piston_set_starmetal", 200, 100L, "piston_set_starmetal", 24, 16, 24, 16, 4)) return;
        if (!checkAssembly(helper, "machine_turbofan", 300, 100L, "machine_turbofan", 8, 4, 12, 1, 12, 3)) return;
        if (!checkAssembly(helper, "machine_turbinegas", 400, 100L, "machine_turbinegas", 10, 12, 4, 4, 1, 12, 3)) return;
        if (!checkAssembly(helper, "machine_industrial_turbine", 200, 100L, "machine_industrial_turbine", 16, 4, 2, 4, 4, 2)) return;
        if (!checkAssembly(helper, "machine_chungus", 600, 100L, "machine_chungus", 6, 16, 12, 16, 5, 3, 1, 48, 16, 16)) return;
        if (!checkAssembly(helper, "fusion_pipes", 100, 100L, "fusion_component", 4, 2, 2, 1)) return;
        if (!checkAssembly(helper, "mp_thruster_10_solid", 100, 100L, "mp_thruster_10_solid", 1, 1, 4, 4)) return;
        if (!checkAssembly(helper, "mp_thruster_15_solid_hexdecuple", 200, 100L, "mp_thruster_15_solid_hexdecuple", 1, 3, 8, 8)) return;
        if (!checkAssembly(helper, "mp_thruster_15_balefire_large", 200, 100L, "mp_thruster_15_balefire_large", 1, 10, 16, 24)) return;
        if (!checkAssembly(helper, "mp_thruster_20_solid_multier", 400, 100L, "mp_thruster_20_solid_multier", 1, 6, 16, 16)) return;
        // Pipe inputs resolve through the new tags, including the existing steel item.
        AssemblyRecipe chem = assembly(helper, "machine_chemical_plant");
        if (chem == null || !chem.input(1).test(new ItemStack(PipesRegistration.item(PipeMaterial.COPPER)))) {
            helper.fail("Chemical plant does not accept copper pipes");
            return;
        }
        AssemblyRecipe gas = assembly(helper, "machine_turbinegas");
        Item steelPipe = BuiltInRegistries.ITEM.get(id("pipes_steel"));
        if (gas == null || !gas.input(3).test(new ItemStack(steelPipe))) {
            helper.fail("Gas turbine does not accept steel pipes via pipes_steel");
            return;
        }
        AssemblyRecipe fusion = assembly(helper, "fusion_pipes");
        if (fusion == null || fusion.output().getCount() != 4 || fusion.output().getTag() == null
                || fusion.output().getTag().getInt("FusionVariant") != 3) {
            helper.fail("Fusion pipes does not output four motor-variant components");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pipes1")
    public static void anvilRecipesUnblocked(GameTestHelper helper) {
        if (AnvilRecipes.getConstruction().size() != 106) {
            helper.fail("Expected 106 anvil construction recipes, got " + AnvilRecipes.getConstruction().size());
            return;
        }
        if (!checkPipeLoop(helper, PipeMaterial.IRON, Components.PLATE_IRON.get())) return;
        if (!checkPipeLoop(helper, PipeMaterial.COPPER, HbmPort.PLATE_COPPER.get())) return;
        if (!checkPipeLoop(helper, PipeMaterial.ALUMINIUM, HbmPort.PLATE_ALUMINIUM.get())) return;
        if (!checkPipeLoop(helper, PipeMaterial.LEAD, HbmPort.PLATE_LEAD.get())) return;
        if (!checkPipeLoop(helper, PipeMaterial.STEEL, HbmPort.PLATE_STEEL.get())) return;
        if (!checkPipeLoop(helper, PipeMaterial.DURA, MissingItemsRegistration.item("plate_dura_steel"))) return;
        if (!checkPipeLoop(helper, PipeMaterial.RUBBER, MissingItems2Registration.item("ingot_rubber"))) return;
        if (!checkAnvilOutput(helper, "machine_rockmill", 2, 4)) return;
        if (!checkAnvilOutput(helper, "pump_steam", 2, 4)) return;
        if (!checkAnvilOutput(helper, "pump_electric", 3, 5)) return;
        if (!checkAnvilOutput(helper, "heater_oilburner", 2, 4)) return;
        if (!checkAnvilOutput(helper, "heater_heatex", 3, 4)) return;
        if (!checkRecycling(helper, "rbmk_boiler", 4, PipeMaterial.COPPER, 6)) return;
        if (!checkFusionRecycling(helper, "fusion_heater", 2, 0.5F)) return;
        if (!checkFusionRecycling(helper, "fusion_hatch", 4, 0.75F)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pipes1")
    public static void stillBlockedRecipesStayAbsent(GameTestHelper helper) {
        for (AssemblyRecipe recipe : AssemblyRecipes.all(helper.getLevel())) {
            if (recipe.output().is(BuiltInRegistries.ITEM.get(id("fusion_component"))) && recipe.output().getCount() == 2) {
                helper.fail("BSCCO fusion component recipe must stay absent (no BSCCO dense wire)");
                return;
            }
        }
        for (String output : new String[]{"heater_electric", "machine_deuterium_tower"}) {
            for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
                if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(BuiltInRegistries.ITEM.get(id(output)))) {
                    helper.fail("Still-blocked anvil recipe was added for " + output);
                    return;
                }
            }
        }
        helper.succeed();
    }

    private static boolean checkPalette(GameTestHelper helper, PipeMaterial material, int light, int dark, int molten, String ore) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark
                || material.moltenColor() != molten || !ore.equals(material.oreDictName())) {
            helper.fail("Palette changed for " + material.id());
            return false;
        }
        return true;
    }

    private static boolean checkAssembly(GameTestHelper helper, String name, int duration, long power, String output, int... counts) {
        AssemblyRecipe recipe = assembly(helper, name);
        if (recipe == null) {
            helper.fail("Missing assembly recipe " + name);
            return false;
        }
        Item expected = BuiltInRegistries.ITEM.get(id(output));
        if (recipe.duration() != duration || recipe.power() != power || recipe.pool() != null || recipe.group() != null
                || recipe.inputCount() != counts.length || !recipe.output().is(expected)) {
            helper.fail("Assembly recipe " + name + " does not carry the original values");
            return false;
        }
        for (int i = 0; i < counts.length; i++) {
            if (recipe.count(i) != counts[i]) {
                helper.fail("Assembly recipe " + name + " input " + i + " count is " + recipe.count(i) + ", expected " + counts[i]);
                return false;
            }
        }
        return true;
    }

    private static AssemblyRecipe assembly(GameTestHelper helper, String name) {
        return (AssemblyRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe).orElse(null);
    }

    private static boolean checkPipeLoop(GameTestHelper helper, PipeMaterial material, Item inputItem) {
        Item output = PipesRegistration.item(material);
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(output) && recipe.output.get(0).stack.getCount() == 1) {
                if (recipe.tierLower != 1 || recipe.input.size() != 1 || recipe.input.get(0).stacksize != 3
                        || !recipe.input.get(0).matches(new ItemStack(inputItem))) {
                    helper.fail("Wrong pipe-loop anvil recipe for " + material.id());
                    return false;
                }
                return true;
            }
        }
        helper.fail("Missing pipe-loop anvil recipe for " + material.id());
        return false;
    }

    private static boolean checkAnvilOutput(GameTestHelper helper, String outputId, int tier, int inputs) {
        Item output = BuiltInRegistries.ITEM.get(id(outputId));
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(output)) {
                if (recipe.tierLower != tier || recipe.input.size() != inputs) {
                    helper.fail("Wrong anvil recipe for " + outputId);
                    return false;
                }
                return true;
            }
        }
        helper.fail("Missing anvil recipe for " + outputId);
        return false;
    }

    private static boolean checkRecycling(GameTestHelper helper, String inputId, int tier, PipeMaterial pipe, int pipeCount) {
        Item input = BuiltInRegistries.ITEM.get(id(inputId));
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.getOverlay() != OverlayType.RECYCLING || recipe.input.size() != 1
                    || !recipe.input.get(0).matches(new ItemStack(input))) continue;
            boolean foundPipe = false;
            for (var out : recipe.output) {
                if (out.stack.is(PipesRegistration.item(pipe)) && out.stack.getCount() == pipeCount) foundPipe = true;
            }
            if (recipe.tierLower != tier || !foundPipe) {
                helper.fail("Wrong recycling recipe for " + inputId);
                return false;
            }
            return true;
        }
        helper.fail("Missing recycling recipe for " + inputId);
        return false;
    }

    private static boolean checkFusionRecycling(GameTestHelper helper, String inputId, int copperPipes, float chance) {
        if (!checkRecycling(helper, inputId, 1, PipeMaterial.COPPER, copperPipes)) return false;
        Item input = BuiltInRegistries.ITEM.get(id(inputId));
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.getOverlay() != OverlayType.RECYCLING || recipe.input.size() != 1
                    || !recipe.input.get(0).matches(new ItemStack(input))) continue;
            for (var out : recipe.output) {
                if (out.stack.is(PipesRegistration.item(PipeMaterial.STEEL)) && out.stack.getCount() == 4) return true;
            }
        }
        helper.fail("Missing steel pipes in fusion recycling for " + inputId);
        return false;
    }

    private static boolean isPng(String path) throws IOException {
        byte[] header = new byte[8];
        try (InputStream in = PipesGameTests.class.getResourceAsStream(path)) {
            if (in == null || in.read(header) != 8) return false;
        }
        return Arrays.equals(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
    }

    private static String readText(String path) throws IOException {
        try (InputStream in = PipesGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
