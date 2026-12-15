package com.hbm.port.item.exotic;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.fusion.FusionForgeRecipes;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.machine.welder.ArcWelderRecipe;
import com.hbm.port.machine.welder.ArcWelderRecipes;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Contract tests for the exotic1 slice: registrations, tags, tints, palettes and every recipe unblocked by these items. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExoticGameTests {

    @GameTest(template = "empty", batch = "exotic1")
    public static void wireRegistrationTagsAndTints(GameTestHelper h) {
        int fine = 0;
        int dense = 0;
        for (ExoticMaterial material : ExoticMaterial.values()) {
            if (material.fine()) {
                fine++;
                checkItem(h, material.fineId());
                ItemStack stack = new ItemStack(ExoticRegistration.item(material.fineId()));
                h.assertTrue(stack.is(tag("wires/fine/" + material.tagName())) && stack.is(tag("wires/fine")), material.fineId() + " fine tags");
                int expected = material.fineTinted() ? material.moltenColor() : 0xFFFFFF;
                h.assertTrue(ExoticRegistration.tint(stack, 0) == expected, material.fineId() + " tint");
            }
            if (material.dense()) {
                dense++;
                checkItem(h, material.denseId());
                ItemStack stack = new ItemStack(ExoticRegistration.item(material.denseId()));
                h.assertTrue(stack.is(tag("wires/dense/" + material.tagName())) && stack.is(tag("wires/dense")), material.denseId() + " dense tags");
                h.assertTrue(ExoticRegistration.tint(stack, 0) == material.moltenColor(), material.denseId() + " tint");
            }
        }
        h.assertTrue(fine == 4 && dense == 8, "wire counts " + fine + "/" + dense);
        h.assertTrue(ExoticRegistration.ids().size() == 32 && ExoticRegistration.creativeItems().size() == 32, "exotic item total");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void plateRegistrationTagsAndTints(GameTestHelper h) {
        int cast = 0;
        int welded = 0;
        for (ExoticMaterial material : ExoticMaterial.values()) {
            if (material.cast()) {
                cast++;
                checkItem(h, material.castId());
                ItemStack stack = new ItemStack(ExoticRegistration.item(material.castId()));
                h.assertTrue(stack.is(tag("plates/cast_" + material.tagName())) && stack.is(tag("plates/cast")), material.castId() + " cast tags");
                h.assertTrue(ExoticRegistration.tint(stack, 0) == material.moltenColor(), material.castId() + " tint");
            }
            if (material.welded()) {
                welded++;
                checkItem(h, material.weldedId());
                ItemStack stack = new ItemStack(ExoticRegistration.item(material.weldedId()));
                h.assertTrue(stack.is(tag("plates/welded/" + material.tagName())) && stack.is(tag("plates/welded")), material.weldedId() + " welded tags");
                h.assertTrue(ExoticRegistration.tint(stack, 0) == material.moltenColor(), material.weldedId() + " tint");
            }
        }
        h.assertTrue(cast == 15 && welded == 5, "plate counts " + cast + "/" + welded);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void materialPalettesMatchOriginal(GameTestHelper h) {
        // Mats palette in enum order: solid light, solid dark, molten.
        int[][] palettes = {
            {0x363636, 0x030303, 0x404040}, {0x32FFFF, 0x005C5C, 0x32FFFF}, {0x77C0D7, 0x39005E, 0x6589B4},
            {0xE6E6B6, 0x1C1C00, 0x8F8F5F}, {0xB76EC9, 0x2F2D42, 0xD576B1}, {0xE3DCBE, 0x3E3719, 0xADA688},
            {0xDBE3EF, 0x7891BE, 0xACBDD9}, {0x82A59C, 0x06281E, 0x42665C}, {0xFF6D6D, 0x720000, 0xF22929},
            {0xCCCCEA, 0x11111A, 0xA5A5D3}, {0xB7B7C9, 0x101022, 0x6B6B8B}, {0xD4D6D6, 0x323D3D, 0x9CA6A6},
            {0xF7DF8F, 0x604308, 0xFBD368}, {0xE19A69, 0x485353, 0x987D65}, {0xDB9462, 0x203331, 0x77644D},
            {0x767BF1, 0x000000, 0x5E62C0}, {0x22A2A2, 0x0F0F0F, 0x22A2A2}, {0x6F6FB4, 0x000011, 0x6F6FB4},
            {0x7582B9, 0x16000E, 0x455289}, {0xA0A0A0, 0x000000, 0x808080}, {0x3AC4DA, 0x09282C, 0x30A4B7}};
        h.assertTrue(ExoticMaterial.values().length == 21 && palettes.length == 21, "material count");
        for (int i = 0; i < palettes.length; i++) {
            ExoticMaterial m = ExoticMaterial.values()[i];
            h.assertTrue(m.solidColorLight() == palettes[i][0] && m.solidColorDark() == palettes[i][1]
                    && m.moltenColor() == palettes[i][2], m.stem() + " palette");
        }
        h.assertTrue(ExoticMaterial.CARBON.fineTexture().equals("wire_carbon")
                && ExoticMaterial.SCHRABIDIUM.fineTexture().equals("wire_schrabidium")
                && ExoticMaterial.MAGNETIZED_TUNGSTEN.fineTexture().equals("wire_magnetized_tungsten")
                && ExoticMaterial.ZIRCONIUM.fineTexture().equals("wire_fine_zirconium"), "fine textures");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void coilUncraftRecipesMatchOriginal(GameTestHelper h) {
        int total = 0;
        for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getId().getNamespace().equals(HbmPort.MOD_ID) && recipe.getId().getPath().startsWith("coils1/")) total++;
        }
        h.assertTrue(total == 8, "coils1 recipe total " + total);
        checkUncraft(h, "hadron_coil_magtung", "wire_dense_magnetized_tungsten", 4);
        checkUncraft(h, "hadron_coil_mese", "wire_dense_dineutronium", 1);
        checkUncraft(h, "hadron_coil_neodymium", "wire_dense_neodymium", 4);
        checkUncraft(h, "hadron_coil_schrabidate", "wire_dense_schrabidate", 2);
        checkUncraft(h, "hadron_coil_schrabidium", "wire_dense_schrabidium", 2);
        checkUncraft(h, "hadron_coil_starmetal", "wire_dense_starmetal", 2);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void cmRecipesMatchOriginal(GameTestHelper h) {
        String[] pattern = {" I ", "IPI", " I "};
        for (String bronze : new String[]{"bismuth_bronze", "arsenic_bronze"}) {
            checkShaped(h, "cm1/cm_block_alloy", "cm_block_alloy", 4, pattern,
                    Map.of('I', stack("ingot_" + bronze), 'P', stack("plate_cast_" + bronze)));
        }
        checkShaped(h, "cm1/cm_block_desh", "cm_block_desh", 4, pattern,
                Map.of('I', stack("ingot_desh"), 'P', stack("plate_cast_desh")));
        for (String resistant : new String[]{"tcalloy", "cdalloy"}) {
            checkShaped(h, "cm1/cm_block_tcalloy", "cm_block_tcalloy", 4, pattern,
                    Map.of('I', stack("ingot_" + resistant), 'P', stack("plate_cast_" + resistant)));
        }
        checkShaped(h, "cm1/cm_flux", "cm_flux", 1, new String[]{"NNN", "ZCZ", "NNN"},
                Map.of('Z', stack("plate_cast_zirconium"), 'N', stack("neutron_reflector"), 'C', stack("reactor_core")));
        int total = 0;
        for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getId().getNamespace().equals(HbmPort.MOD_ID) && recipe.getId().getPath().startsWith("cm1/")) total++;
        }
        h.assertTrue(total == 26, "cm1 recipe total " + total);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void chemBatteryRecipesMatchOriginal(GameTestHelper h) {
        ChemicalPlantRecipe schrabidium = ChemicalPlantRecipes.byName(h.getLevel(), "chem.batteryschrabidium");
        h.assertTrue(schrabidium != null, "chem.batteryschrabidium loaded");
        h.assertTrue(schrabidium.duration() == 100 && schrabidium.power() == 25_000L
                && schrabidium.itemInputCount() == 2 && schrabidium.itemInput(0).count() == 24 && schrabidium.itemInput(1).count() == 8
                && schrabidium.itemInput(0).ingredient().test(stack("powder_schrabidium"))
                && schrabidium.itemInput(1).ingredient().test(stack("plate_cast_bismuth_bronze"))
                && schrabidium.itemInput(1).ingredient().test(stack("plate_cast_arsenic_bronze"))
                && schrabidium.fluidInputCount() == 1 && schrabidium.fluidInput(0).fluid() == HbmFluids.HELIUM4
                && schrabidium.fluidInput(0).amount() == 8_000
                && schrabidium.itemOutput(0).stack().is(item("battery_pack_battery_schrabidium")), "batteryschrabidium values");
        ChemicalPlantRecipe quantum = ChemicalPlantRecipes.byName(h.getLevel(), "chem.batteryquantum");
        h.assertTrue(quantum != null, "chem.batteryquantum loaded");
        h.assertTrue(quantum.duration() == 100 && quantum.power() == 100_000L && quantum.itemInputCount() == 3
                && quantum.itemInput(0).count() == 24 && quantum.itemInput(1).count() == 32 && quantum.itemInput(2).count() == 16
                && quantum.itemInput(0).ingredient().test(stack("wire_dense_bscco"))
                && quantum.itemInput(1).ingredient().test(stack("pellet_charged"))
                && quantum.itemInput(2).ingredient().test(stack("ingot_cft"))
                && quantum.fluidInput(0).fluid() == HbmFluids.PERFLUOROMETHYL_COLD && quantum.fluidInput(0).amount() == 8_000
                && quantum.fluidOutputCount() == 1 && quantum.fluidOutput(0).fluid() == HbmFluids.PERFLUOROMETHYL
                && quantum.fluidOutput(0).amount() == 8_000
                && quantum.itemOutput(0).stack().is(item("battery_pack_battery_quantum")), "batteryquantum values");
        h.assertTrue(!ChemicalPlantRecipes.SKIPPED_NAMES.contains("chem.batteryschrabidium")
                && !ChemicalPlantRecipes.SKIPPED_NAMES.contains("chem.batteryquantum"), "battery recipes off skip list");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void assemblyCapacitorFusionWatzRecipesMatchOriginal(GameTestHelper h) {
        AssemblyRecipe niobium = assembly(h, "battery_pack_capacitor_niobium");
        h.assertTrue(niobium != null && niobium.duration() == 100 && niobium.power() == 1_000L && niobium.inputCount() == 2
                && niobium.count(0) == 12 && niobium.count(1) == 24
                && niobium.input(0).test(stack("ingot_polymer")) && niobium.input(0).test(stack("ingot_bakelite"))
                && niobium.input(1).test(stack("wire_dense_niobium"))
                && niobium.output().is(item("battery_pack_capacitor_niobium")), "capacitorniobium");
        AssemblyRecipe spark = assembly(h, "battery_pack_capacitor_spark");
        h.assertTrue(spark != null && spark.duration() == 100 && spark.power() == 100_000L && spark.inputCount() == 4
                && spark.count(0) == 12 && spark.count(1) == 32 && spark.count(2) == 32 && spark.count(3) == 16
                && spark.inputFluid() == HbmFluids.PERFLUOROMETHYL_COLD && spark.inputFluidAmount() == 8_000
                && spark.outputFluid() == HbmFluids.PERFLUOROMETHYL && spark.outputFluidAmount() == 8_000
                && spark.output().is(item("battery_pack_capacitor_spark")), "capacitorspark (assembly fluids, asmfluid1)");
        checkAssembly(h, "fusion_bscco", "fusion_component", 2, 100, 100, new int[]{1, 1, 1, 4});
        checkAssembly(h, "fusion_core", "struct_torus_core", 1, 600, 100, new int[]{8, 32, 8, 4});
        checkAssembly(h, "fusion_klystron", "fusion_klystron", 1, 300, 100, new int[]{4, 16, 32, 16, 8, 2});
        checkAssembly(h, "fusion_collector", "fusion_collector", 1, 300, 100, new int[]{4, 16, 16, 4});
        checkAssembly(h, "fusion_breeder", "fusion_breeder", 1, 300, 100, new int[]{4, 4, 16, 16});
        checkAssembly(h, "fusion_boiler", "fusion_boiler", 1, 300, 100, new int[]{16, 16, 8, 16});
        checkAssembly(h, "fusion_mhdt", "fusion_mhdt", 1, 1200, 100, new int[]{16, 64, 16, 64, 4});
        checkAssembly(h, "fusion_coupler", "fusion_coupler", 1, 300, 100, new int[]{4, 32, 16, 4});
        checkAssembly(h, "fusion_plasma_forge", "fusion_plasma_forge", 1, 1200, 100, new int[]{8, 32, 16, 4});
        AssemblyRecipe mhdt = assembly(h, "fusion_mhdt");
        h.assertTrue(mhdt.input(0).test(stack("plate_welded_tcalloy")) && mhdt.input(0).test(stack("plate_welded_cdalloy"))
                && mhdt.input(2).test(stack("plate_cast_bismuth_bronze")) && mhdt.input(3).test(stack("wire_dense_schrabidate")), "fusionmhdt exotic inputs");
        AssemblyRecipe casing = assembly(h, "watz_end");
        h.assertTrue(casing != null && casing.duration() == 100 && casing.power() == 100L && casing.inputCount() == 3
                && casing.count(0) == 1 && casing.count(1) == 3 && casing.count(2) == 2
                && casing.input(0).test(stack("plate_welded_tcalloy")) && casing.input(0).test(stack("plate_welded_cdalloy"))
                && casing.input(1).test(stack("ingot_boron")) && casing.input(2).test(stack("plate_welded_steel"))
                && casing.output().is(item("watz_end")) && casing.output().getCount() == 3, "watzcasing");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void watzCraftingAndArcWelderRecipesMatchOriginal(GameTestHelper h) {
        for (String resistant : new String[]{"tcalloy", "cdalloy"}) {
            checkShaped(h, "watz_pump", "watz_pump", 1, new String[]{"MPM", "PCP", "PSP"},
                    Map.of('M', stack("motor_desh"), 'P', stack("plate_cast_" + resistant),
                            'C', stack("circuit_bismoid"), 'S', stack("pipes_dura_steel")));
            checkShaped(h, "struct_watz_core", "struct_watz_core", 1, new String[]{"CBC", "BHB", "CBC"},
                    Map.of('C', stack("circuit_advanced"), 'B', stack("plate_cast_" + resistant), 'H', stack("watz_cooler")));
        }
        checkArcWelder(h, "plate_welded_zirconium", 600, 10_000L, null, 0);
        checkArcWelder(h, "plate_welded_tcalloy", 1200, 1_000_000L, HbmFluids.OXYGEN, 1_000);
        checkArcWelder(h, "plate_welded_cdalloy", 1200, 1_000_000L, HbmFluids.OXYGEN, 1_000);
        checkArcWelder(h, "plate_welded_combine_steel", 1200, 10_000_000L, HbmFluids.REFORMGAS, 1_000);
        checkArcWelder(h, "plate_welded_osmiridium", 6000, 50_000_000L, HbmFluids.REFORMGAS, 16_000);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void plasmaForgeWeldAndDfcRecipesMatchOriginal(GameTestHelper h) {
        h.assertTrue(FusionForgeRecipes.all().size() == 29, "plasma forge total " + FusionForgeRecipes.all().size());
        h.assertTrue(FusionForgeRecipes.inGroup(FusionForgeRecipes.GROUP_PLATES).size() == 11, "weld group size");
        checkWeld(h, "plsm.weldzirconium", "plate_cast_zirconium", "plate_welded_zirconium", 300, 10_000L, null, 0);
        checkWeld(h, "plsm.weldtcalloy", "plate_cast_tcalloy", "plate_welded_tcalloy", 600, 1_000_000L, HbmFluids.OXYGEN, 1_000);
        checkWeld(h, "plsm.weldcdalloy", "plate_cast_cdalloy", "plate_welded_cdalloy", 600, 1_000_000L, HbmFluids.OXYGEN, 1_000);
        checkWeld(h, "plsm.weldcmb", "plate_cast_combine_steel", "plate_welded_combine_steel", 600, 10_000_000L, HbmFluids.REFORMGAS, 1_000);
        checkWeld(h, "plsm.weldosmiridium", "plate_cast_osmiridium", "plate_welded_osmiridium", 3000, 50_000_000L, HbmFluids.REFORMGAS, 16_000);
        checkDfc(h, "plsm.dfcemitter", "dfc_emitter", "wire_dense_starmetal");
        checkDfc(h, "plsm.dfcreceiver", "dfc_receiver", "plate_cast_starmetal");
        checkDfc(h, "plsm.dfcinjector", "dfc_injector", "plate_cast_saturnite");
        checkDfc(h, "plsm.dfcstabilizer", "dfc_stabilizer", "wire_dense_schrabidate");
        h.assertTrue(FusionForgeRecipes.byName("plsm.dfccore") != null, "dfccore ported by exp1 (singularity now exists)");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void pressAndAnvilFineWireRecipesMatchOriginal(GameTestHelper h) {
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_IRON_WIRE.get());
        String[][] rows = {
            {"ingot_graphite", "wire_fine_carbon"}, {"ingot_schrabidium", "wire_fine_schrabidium"},
            {"ingot_zirconium", "wire_fine_zirconium"}, {"ingot_magnetized_tungsten", "wire_fine_magnetized_tungsten"}};
        for (String[] row : rows) {
            ItemStack out = PressRecipes.getOutput(stack(row[0]), stamp);
            h.assertTrue(out.is(item(row[1])) && out.getCount() == 8, "press " + row[1]);
            boolean found = false;
            for (AnvilRecipes.AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
                if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(item(row[1]))
                        && recipe.output.get(0).stack.getCount() == 8) {
                    found = true;
                    h.assertTrue(recipe.tierLower == 4 && recipe.input.size() == 1
                            && recipe.input.get(0).matches(stack(row[0])), "anvil " + row[1]);
                }
            }
            h.assertTrue(found, "anvil recipe for " + row[1]);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "exotic1")
    public static void assetsModelsAndTexturesExist(GameTestHelper h) {
        for (ExoticMaterial material : ExoticMaterial.values()) {
            if (material.fine()) checkModel(h, material.fineId(), material.fineTexture());
            if (material.dense()) checkModel(h, material.denseId(), "wire_dense_" + material.stem());
            if (material.cast()) checkModel(h, material.castId(), "plate_cast");
            if (material.welded()) checkModel(h, material.weldedId(), "plate_welded");
        }
        h.assertTrue("2b0bca9985aa91e8c01b16e18bbe2405ff8bce3aaffce39d40ce5717cc817a3d".equals(sha(h, "/assets/hbm/textures/item/wire_carbon.png")), "wire_carbon byte-identical");
        h.assertTrue("c8d8087dcecdcb4d1d43fdc8b0c3a5d4c7941f7b76774356015d97832cbd3d9e".equals(sha(h, "/assets/hbm/textures/item/wire_schrabidium.png")), "wire_schrabidium byte-identical");
        h.assertTrue("473abf76ede32ea7f6220ecb4e75ce65e262d894461001bcc8e69f1e620f20bc".equals(sha(h, "/assets/hbm/textures/item/wire_magnetized_tungsten.png")), "wire_magnetized_tungsten byte-identical");
        h.succeed();
    }

    private static void checkItem(GameTestHelper h, String id) {
        Item item = ExoticRegistration.item(id);
        h.assertTrue(item != null && BuiltInRegistries.ITEM.get(id(id)) == item, id + " registered");
        h.assertTrue(id(id).equals(BuiltInRegistries.ITEM.getKey(item)), id + " registry id");
        h.assertTrue(new ItemStack(item).getMaxStackSize() == 64, id + " stack size");
        h.assertTrue(item.getDescriptionId().equals("item.hbm." + id), id + " description id");
    }

    private static void checkUncraft(GameTestHelper h, String coil, String wire, int count) {
        Recipe<?> raw = h.getLevel().getRecipeManager().byKey(id("coils1/" + coil + "_uncraft")).orElse(null);
        h.assertTrue(raw instanceof CraftingRecipe, coil + " uncraft missing");
        CraftingRecipe recipe = (CraftingRecipe) raw;
        TransientCraftingContainer grid = grid();
        grid.setItem(0, stack(coil));
        ItemStack result = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(recipe.matches(grid, h.getLevel()) && recipe.getIngredients().size() == 1
                && result.is(item(wire)) && result.getCount() == count, coil + " uncraft result " + result);
        grid.setItem(0, new ItemStack(Items.STICK));
        h.assertTrue(!recipe.matches(grid, h.getLevel()), coil + " uncraft rejects other input");
    }

    private static void checkShaped(GameTestHelper h, String recipePath, String resultId, int count, String[] pattern,
                                    Map<Character, ItemStack> keys) {
        Recipe<?> raw = h.getLevel().getRecipeManager().byKey(id(recipePath)).orElse(null);
        h.assertTrue(raw instanceof CraftingRecipe, recipePath + " missing");
        CraftingRecipe recipe = (CraftingRecipe) raw;
        TransientCraftingContainer grid = grid();
        for (int row = 0; row < pattern.length; row++) {
            for (int column = 0; column < pattern[row].length(); column++) {
                char key = pattern[row].charAt(column);
                if (key != ' ') grid.setItem(row * 3 + column, keys.get(key).copy());
            }
        }
        ItemStack out = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(recipe.matches(grid, h.getLevel()) && out.is(item(resultId)) && out.getCount() == count,
                recipePath + " got " + out);
    }

    private static void checkAssembly(GameTestHelper h, String name, String output, int count, int duration, long power,
                                      int[] counts) {
        AssemblyRecipe recipe = assembly(h, name);
        h.assertTrue(recipe != null && recipe.duration() == duration && recipe.power() == power
                && recipe.pool() == null && recipe.inputCount() == counts.length
                && recipe.output().is(item(output)) && recipe.output().getCount() == count, name + " values");
        for (int i = 0; i < counts.length; i++) {
            h.assertTrue(recipe.count(i) == counts[i], name + " input " + i + " count");
        }
    }

    private static void checkArcWelder(GameTestHelper h, String stemId, int duration, long consumption,
                                       com.hbm.port.api.fluid.HbmFluid fluid, int fluidAmount) {
        ArcWelderRecipe recipe = ArcWelderRecipes.byId(h.getLevel(), id("arc_welder/" + stemId));
        h.assertTrue(recipe != null && recipe.duration() == duration && recipe.consumption() == consumption
                && recipe.fluid() == fluid && recipe.fluidAmount() == fluidAmount
                && recipe.output().is(item(stemId)) && recipe.output().getCount() == 1
                && recipe.ingredients().size() == 1 && recipe.ingredients().get(0).count() == 2
                && recipe.ingredients().get(0).ingredient().test(stack(stemId.replace("plate_welded_", "plate_cast_"))),
                stemId + " arc welder");
    }

    private static void checkWeld(GameTestHelper h, String name, String cast, String welded, int duration, long power,
                                  com.hbm.port.api.fluid.HbmFluid fluid, int fluidAmount) {
        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(name);
        h.assertTrue(recipe != null && recipe.ignitionTemp() == 500_000L && recipe.duration() == duration
                && recipe.power() == power && recipe.inputFluid() == fluid && recipe.inputFluidAmount() == fluidAmount
                && FusionForgeRecipes.GROUP_PLATES.equals(recipe.group())
                && recipe.inputs().size() == 1 && recipe.inputs().get(0).count() == 2
                && recipe.inputs().get(0).matchesIngredient(stack(cast))
                && recipe.output().is(item(welded)), name);
    }

    private static void checkDfc(GameTestHelper h, String name, String output, String secondInput) {
        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(name);
        h.assertTrue(recipe != null && recipe.ignitionTemp() == 50_000_000L && recipe.duration() == 1200
                && recipe.power() == 10_000_000L && recipe.inputFluid() == HbmFluids.STELLAR_FLUX
                && recipe.inputFluidAmount() == 4_000 && recipe.output().is(item(output))
                && recipe.inputs().size() >= 2 && recipe.inputs().get(0).count() == 16
                && recipe.inputs().get(0).matchesIngredient(stack("plate_welded_osmiridium"))
                && recipe.inputs().get(1).matchesIngredient(stack(secondInput)), name);
    }

    private static void checkModel(GameTestHelper h, String itemId, String texture) {
        JsonObject model;
        try (InputStream stream = ExoticGameTests.class.getResourceAsStream("/assets/hbm/models/item/" + itemId + ".json")) {
            h.assertTrue(stream != null, itemId + " model exists");
            model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            throw new IllegalStateException("Bad model " + itemId + ": " + exception.getMessage(), exception);
        }
        h.assertTrue("minecraft:item/generated".equals(model.get("parent").getAsString()), itemId + " model parent");
        h.assertTrue(("hbm:item/" + texture).equals(model.getAsJsonObject("textures").get("layer0").getAsString()), itemId + " model texture");
        h.assertTrue(ExoticGameTests.class.getResourceAsStream("/assets/hbm/textures/item/" + texture + ".png") != null, itemId + " texture exists");
    }

    private static AssemblyRecipe assembly(GameTestHelper h, String name) {
        return h.getLevel().getRecipeManager().byKey(id("assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe)
                .map(candidate -> (AssemblyRecipe) candidate)
                .orElse(null);
    }

    private static TransientCraftingContainer grid() {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return true; }
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }

    private static String sha(GameTestHelper h, String path) {
        try (InputStream stream = ExoticGameTests.class.getResourceAsStream(path)) {
            if (stream == null) return null;
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));
        } catch (Exception exception) {
            h.fail("Could not hash " + path + ": " + exception.getMessage());
            return null;
        }
    }

    private static Item item(String name) { return BuiltInRegistries.ITEM.get(id(name)); }
    private static ItemStack stack(String name) { return new ItemStack(item(name)); }
    private static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path)); }
}
