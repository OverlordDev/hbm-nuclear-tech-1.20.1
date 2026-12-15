package com.hbm.port.item.partsauto;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.parts2.Parts2Registration;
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

/** Game tests for the autogen part items: registration, tags, tints, models and the unblocked recipes. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PartsAutoGameTests {

    @GameTest(template = "empty", batch = "parts1")
    public static void genericPartItemsKeepOriginalIdsTexturesAndStacks(GameTestHelper helper) {
        for (GenericPartType part : GenericPartType.values()) {
            Item item = registryItem(part.id());
            if (item == Items.AIR || item != PartsAutoRegistration.item(part)) {
                helper.fail("Missing generic part item " + part.id());
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Wrong stack size for " + part.id());
                return;
            }
            if (!PartsAutoRegistration.creativeItems().contains(item)) {
                helper.fail("Missing creative entry for " + part.id());
                return;
            }
            if (PartsAutoRegistration.tint(new ItemStack(item), 0) != 0xFFFFFF) {
                helper.fail("Generic part must stay untinted: " + part.id());
                return;
            }
        }
        if (!checkPart(helper, GenericPartType.PISTON_PNEUMATIC, "piston_pneumatic", 0)) return;
        if (!checkPart(helper, GenericPartType.PISTON_HYDRAULIC, "piston_hydraulic", 1)) return;
        if (!checkPart(helper, GenericPartType.PISTON_ELECTRIC, "piston_electric", 2)) return;
        if (!checkPart(helper, GenericPartType.LDE, "low_density_element", 3)) return;
        if (!checkPart(helper, GenericPartType.HDE, "heavy_duty_element", 4)) return;
        if (!checkPart(helper, GenericPartType.GLASS_POLARIZED, "glass_polarized", 5)) return;
        if (!checkPart(helper, GenericPartType.ALCLAD, "plate_alclad_generic", 6)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "parts1")
    public static void mechanismAndShellItemsKeepOriginalIdsPalettesAndTags(GameTestHelper helper) {
        for (MechanismMaterial material : MechanismMaterial.values()) {
            Item item = registryItem(material.id());
            if (item == Items.AIR || item != PartsAutoRegistration.item(material)) {
                helper.fail("Missing mechanism item " + material.id());
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64 || !PartsAutoRegistration.creativeItems().contains(item)) {
                helper.fail("Wrong stack or creative entry for " + material.id());
                return;
            }
            if (!new ItemStack(item).is(tag("mechanisms/" + material.tagName())) || !new ItemStack(item).is(tag("mechanisms"))) {
                helper.fail("Missing mechanism tags for " + material.id());
                return;
            }
            if (PartsAutoRegistration.tint(new ItemStack(item), 0) != material.moltenColor()) {
                helper.fail("Wrong tint for " + material.id());
                return;
            }
            if (!PartsAutoRegistration.creativeItems().contains(item)) {
                helper.fail("Missing creative entry for " + material.id());
                return;
            }
        }
        for (AdditionalShellMaterial material : AdditionalShellMaterial.values()) {
            Item item = registryItem(material.id());
            if (item == Items.AIR || item != PartsAutoRegistration.item(material)) {
                helper.fail("Missing shell item " + material.id());
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64 || !PartsAutoRegistration.creativeItems().contains(item)) {
                helper.fail("Wrong stack or creative entry for " + material.id());
                return;
            }
            if (!new ItemStack(item).is(tag("shells/" + material.tagName())) || !new ItemStack(item).is(tag("shells"))) {
                helper.fail("Missing shell tags for " + material.id());
                return;
            }
            if (PartsAutoRegistration.tint(new ItemStack(item), 0) != material.moltenColor()) {
                helper.fail("Wrong tint for " + material.id());
                return;
            }
        }
        if (!checkMechanismPalette(helper, MechanismMaterial.GUNMETAL, 0xFFEF3F, 0xAD3600, 0xF9C62C, "gunMechanismGunMetal")) return;
        if (!checkMechanismPalette(helper, MechanismMaterial.WEAPONSTEEL, 0xA0A0A0, 0x000000, 0x808080, "gunMechanismWeaponSteel")) return;
        if (!checkMechanismPalette(helper, MechanismMaterial.SATURNITE, 0x3AC4DA, 0x09282C, 0x30A4B7, "gunMechanismSaturnite")) return;
        if (!checkShellPalette(helper, AdditionalShellMaterial.WEAPONSTEEL, 0xA0A0A0, 0x000000, 0x808080, "shellWeaponSteel")) return;
        if (!checkShellPalette(helper, AdditionalShellMaterial.SATURNITE, 0x3AC4DA, 0x09282C, 0x30A4B7, "shellSaturnite")) return;
        if (PartsAutoRegistration.creativeItems().size() != 12) {
            helper.fail("Expected 12 creative part entries, got " + PartsAutoRegistration.creativeItems().size());
            return;
        }
        // The four basic shells stay with the parts2 slice and are not re-registered here.
        Item steelShell = registryItem("shell_steel");
        if (steelShell == Items.AIR || steelShell != Parts2Registration.item("shell_steel")
                || PartsAutoRegistration.item("shell_steel") != null) {
            helper.fail("Basic steel shell must come from Parts2Registration only");
            return;
        }
        for (String invented : new String[]{"mechanism_iron", "shell_iron", "shell_gunmetal", "part_generic_steel", "part_generic_piston"}) {
            if (registryItem(invented) != Items.AIR || PartsAutoRegistration.item(invented) != null) {
                helper.fail("Invented part item " + invented);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "parts1")
    public static void modelsAndTexturesExist(GameTestHelper helper) throws IOException {
        for (GenericPartType part : GenericPartType.values()) {
            if (!isPng("/assets/hbm/textures/item/" + part.texture() + ".png")) {
                helper.fail("Missing generic part texture " + part.texture());
                return;
            }
            String model = readText("/assets/hbm/models/item/" + part.id() + ".json");
            if (model == null || !model.contains("\"layer0\": \"hbm:item/" + part.texture() + "\"")) {
                helper.fail("Wrong item model for " + part.id());
                return;
            }
        }
        if (!isPng("/assets/hbm/textures/item/part_mechanism.png") || !isPng("/assets/hbm/textures/item/shell.png")) {
            helper.fail("Missing shared mechanism/shell texture");
            return;
        }
        for (MechanismMaterial material : MechanismMaterial.values()) {
            String model = readText("/assets/hbm/models/item/" + material.id() + ".json");
            if (model == null || !model.contains("\"layer0\": \"hbm:item/part_mechanism\"")) {
                helper.fail("Wrong item model for " + material.id());
                return;
            }
        }
        for (AdditionalShellMaterial material : AdditionalShellMaterial.values()) {
            String model = readText("/assets/hbm/models/item/" + material.id() + ".json");
            if (model == null || !model.contains("\"layer0\": \"hbm:item/shell\"")) {
                helper.fail("Wrong item model for " + material.id());
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "parts1")
    public static void assemblyRecipesUnblocked(GameTestHelper helper) {
        if (AssemblyRecipes.all(helper.getLevel()).size() != 229) {
            helper.fail("Expected 229 assembly recipes, got " + AssemblyRecipes.all(helper.getLevel()).size());
            return;
        }
        if (AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size() != 226) {
            helper.fail("Expected 226 plate-pool available recipes, got "
                    + AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size());
            return;
        }
        if (!checkAssembly(helper, "machine_epress", 100, 100L, "machine_epress", 8, 4, 2, 1)) return;
        if (!checkAssembly(helper, "part_generic_alclad", 200, 50000L, "part_generic_alclad", 8, 2)) return;
        if (!checkAssembly(helper, "part_generic_alclad_alt", 600, 1000L, "part_generic_alclad", 4, 8)) return;
        if (!checkAssembly(helper, "missile_soyuz", 6000, 25000L, "missile_soyuz", 32, 64, 64, 12, 12, 4, 32, 4)) return;
        if (!checkAssembly(helper, "missile_soyuz_lander", 2400, 25000L, "missile_soyuz_lander", 4, 16, 16, 3, 3, 12, 8)) return;
        if (!checkAssembly(helper, "missile_lambda", 1200, 50000L, "missile_lambda", 32, 12, 64, 24, 1)) return;
        if (!checkAssembly(helper, "satellite_science", 1200, 25000L, "satellite_science", 16, 32, 16, 4, 16, 1)) return;
        if (!checkAssembly(helper, "satellite_science_sensor", 600, 25000L, "satellite_science_sensor", 1, 4, 1, 1)) return;
        if (!checkAssembly(helper, "satellite_spy", 1200, 25000L, "satellite_spy", 16, 32, 16, 8, 16, 3)) return;
        if (!checkAssembly(helper, "satellite_scanner", 1200, 25000L, "satellite_scanner", 16, 32, 32, 16, 16, 3)) return;
        if (!checkAssembly(helper, "satellite_radar", 1200, 25000L, "satellite_radar", 16, 32, 32, 16, 4, 3)) return;
        if (!checkAssembly(helper, "satellite_relay", 1200, 25000L, "satellite_relay", 16, 16, 24, 16, 1)) return;
        if (!checkAssembly(helper, "satellite_asat", 1200, 25000L, "satellite_asat", 24, 12, 1, 16, 5)) return;
        if (!checkAssembly(helper, "satellite_asat_ammo", 600, 25000L, "satellite_asat_ammo", 12, 32, 16, 32, 1)) return;
        AssemblyRecipe epress = assembly(helper, "machine_epress");
        if (epress == null || !epress.input(2).test(new ItemStack(PartsAutoRegistration.item(GenericPartType.PISTON_HYDRAULIC)))) {
            helper.fail("Electric press does not accept hydraulic pistons");
            return;
        }
        AssemblyRecipe science = assembly(helper, "satellite_science");
        if (science == null || !science.input(4).test(new ItemStack(PartsAutoRegistration.item(GenericPartType.LDE)))) {
            helper.fail("Space lab does not accept low-density elements");
            return;
        }
        AssemblyRecipe asatAmmo = assembly(helper, "satellite_asat_ammo");
        if (asatAmmo == null || !asatAmmo.input(0).test(new ItemStack(PartsAutoRegistration.item(AdditionalShellMaterial.WEAPONSTEEL)))
                || !asatAmmo.input(2).test(new ItemStack(PartsAutoRegistration.item(GenericPartType.ALCLAD)))) {
            helper.fail("ASAT missile does not accept weapon-steel shells and alclad");
            return;
        }
        AssemblyRecipe asat = assembly(helper, "satellite_asat");
        if (asat == null || !asat.input(0).test(new ItemStack(PartsAutoRegistration.item(AdditionalShellMaterial.SATURNITE)))) {
            helper.fail("ASAT platform does not accept saturnite shells");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "parts1")
    public static void chemicalPlantRecipesUnblocked(GameTestHelper helper) {
        if (ChemicalPlantRecipes.all(helper.getLevel()).size() != 65) {
            helper.fail("Expected 65 chemical plant recipes, got " + ChemicalPlantRecipes.all(helper.getLevel()).size());
            return;
        }
        if (ChemicalPlantRecipes.SKIPPED_NAMES.size() != 17) {
            helper.fail("Expected 17 skipped chemical plant recipes, got " + ChemicalPlantRecipes.SKIPPED_NAMES.size());
            return;
        }
        ChemicalPlantRecipe light = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.lightconstruction");
        if (light == null || light.duration() != 400 || light.power() != 25000L || light.pool() != null
                || light.itemInputCount() != 1 || light.itemInput(0).count() != 2
                || !light.itemInput(0).ingredient().test(new ItemStack(registryItem("plate_dura_steel")))
                || light.fluidInputCount() != 3 || light.itemOutputCount() != 1
                || !light.itemOutput(0).stack().is(PartsAutoRegistration.item(GenericPartType.ALCLAD))
                || light.itemOutput(0).stack().getCount() != 1) {
            helper.fail("chem.lightconstruction does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, light, 0, "XYLENE", 1000) || !checkFluid(helper, light, 1, "PHOSGENE", 1000)
                || !checkFluid(helper, light, 2, "SOURGAS", 4000)) return;
        ChemicalPlantRecipe carbon = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.carboncarbon");
        if (carbon == null || carbon.duration() != 400 || carbon.power() != 100000L || carbon.pool() != null
                || carbon.itemInputCount() != 2 || carbon.itemInput(0).count() != 8
                || !carbon.itemInput(0).ingredient().test(new ItemStack(registryItem("coke_coal")))
                || !carbon.itemInput(0).ingredient().test(new ItemStack(registryItem("coke_petroleum")))
                || carbon.itemInput(1).count() != 1
                || !carbon.itemInput(1).ingredient().test(new ItemStack(registryItem("plate_titanium")))
                || carbon.fluidInputCount() != 2 || carbon.itemOutputCount() != 1
                || !carbon.itemOutput(0).stack().is(PartsAutoRegistration.item(GenericPartType.ALCLAD))
                || carbon.itemOutput(0).stack().getCount() != 1) {
            helper.fail("chem.carboncarbon does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, carbon, 0, "HEAVYOIL_VACUUM", 1000) || !checkFluid(helper, carbon, 1, "SYNGAS", 8000)) return;
        ChemicalPlantRecipe polarized = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.polarized");
        if (polarized == null || polarized.duration() != 100 || polarized.power() != 500L || polarized.pool() != null
                || polarized.itemInputCount() != 1 || polarized.itemInput(0).count() != 1
                || !polarized.itemInput(0).ingredient().test(new ItemStack(Items.GLASS_PANE))
                || polarized.fluidInputCount() != 1 || polarized.itemOutputCount() != 1
                || !polarized.itemOutput(0).stack().is(PartsAutoRegistration.item(GenericPartType.GLASS_POLARIZED))
                || polarized.itemOutput(0).stack().getCount() != 16) {
            helper.fail("chem.polarized does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, polarized, 0, "PETROLEUM", 1000)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "parts1")
    public static void anvilShellLoopUnblocked(GameTestHelper helper) {
        if (AnvilRecipes.getConstruction().size() != 108) {
            helper.fail("Expected 108 anvil construction recipes, got " + AnvilRecipes.getConstruction().size());
            return;
        }
        if (!checkShellLoop(helper, AdditionalShellMaterial.WEAPONSTEEL, "plate_weaponsteel")) return;
        if (!checkShellLoop(helper, AdditionalShellMaterial.SATURNITE, "plate_saturnite")) return;
        if (!checkBasicShellLoop(helper)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "parts1")
    public static void stillBlockedRecipesStayAbsent(GameTestHelper helper) {
        for (String name : new String[]{"turret_chekhov", "machine_fel", "satellite_precision_laser", "satellite_death_ray",
                "satellite_detector", "satellite_xenium_resonator", "satellite_miner_astro", "satellite_miner_lunar",
                "satellite_science_assembler", "machine_tracking_radar"}) {
            if (helper.getLevel().getRecipeManager().byKey(id("assembly/" + name)).isPresent()) {
                helper.fail("Still-blocked assembly recipe was added: " + name);
                return;
            }
        }
        for (String name : new String[]{"chem.c4", "chem.concrete", "chem.tarsand", "chem.batteryschrabidium"}) {
            if (ChemicalPlantRecipes.byName(helper.getLevel(), name) != null
                    || !ChemicalPlantRecipes.SKIPPED_NAMES.contains(name)) {
                helper.fail("Still-blocked chemical plant recipe mishandled: " + name);
                return;
            }
        }
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(registryItem("shell_gunmetal"))) {
                helper.fail("Invented gunmetal shell recipe was added");
                return;
            }
        }
        helper.succeed();
    }

    private static boolean checkPart(GameTestHelper helper, GenericPartType part, String texture, int meta) {
        if (!part.texture().equals(texture) || part.meta() != meta
                || !part.id().equals("part_generic_" + part.langName())) {
            helper.fail("Generic part mapping changed for " + part.id());
            return false;
        }
        return true;
    }

    private static boolean checkMechanismPalette(GameTestHelper helper, MechanismMaterial material, int light, int dark, int molten, String ore) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark
                || material.moltenColor() != molten || !ore.equals(material.oreDictName())) {
            helper.fail("Mechanism palette changed for " + material.id());
            return false;
        }
        return true;
    }

    private static boolean checkShellPalette(GameTestHelper helper, AdditionalShellMaterial material, int light, int dark, int molten, String ore) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark
                || material.moltenColor() != molten || !ore.equals(material.oreDictName())) {
            helper.fail("Shell palette changed for " + material.id());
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
        Item expected = registryItem(output);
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
                .byKey(id("assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe).orElse(null);
    }

    private static boolean checkFluid(GameTestHelper helper, ChemicalPlantRecipe recipe, int index, String fluid, int amount) {
        var input = recipe.fluidInput(index);
        if (input.fluid() != HbmFluids.fromName(fluid) || input.amount() != amount || input.pressure() != 0) {
            helper.fail("Wrong fluid input " + index + " for " + recipe.name());
            return false;
        }
        return true;
    }

    private static boolean checkShellLoop(GameTestHelper helper, AdditionalShellMaterial material, String plateId) {
        Item output = PartsAutoRegistration.item(material);
        Item plate = MissingItems2Registration.item(plateId);
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(output) && recipe.output.get(0).stack.getCount() == 1) {
                if (recipe.tierLower != 1 || recipe.input.size() != 1 || recipe.input.get(0).stacksize != 4
                        || plate == null || !recipe.input.get(0).matches(new ItemStack(plate))) {
                    helper.fail("Wrong shell-loop anvil recipe for " + material.id());
                    return false;
                }
                return true;
            }
        }
        helper.fail("Missing shell-loop anvil recipe for " + material.id());
        return false;
    }

    private static boolean checkBasicShellLoop(GameTestHelper helper) {
        Item output = Parts2Registration.item("shell_steel");
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(output)) {
                if (recipe.tierLower != 1 || recipe.input.size() != 1 || recipe.input.get(0).stacksize != 4
                        || !recipe.input.get(0).matches(new ItemStack(registryItem("plate_steel")))) {
                    helper.fail("Basic steel shell-loop recipe changed");
                    return false;
                }
                return true;
            }
        }
        helper.fail("Missing basic steel shell-loop recipe");
        return false;
    }

    private static Item registryItem(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static boolean isPng(String path) throws IOException {
        byte[] header = new byte[8];
        try (InputStream in = PartsAutoGameTests.class.getResourceAsStream(path)) {
            if (in == null || in.read(header) != 8) return false;
        }
        return Arrays.equals(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
    }

    private static String readText(String path) throws IOException {
        try (InputStream in = PartsAutoGameTests.class.getResourceAsStream(path)) {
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
