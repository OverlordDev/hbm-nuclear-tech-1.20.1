package com.hbm.port.recipe;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.machines7.Machines7Registration;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.item.ItemStamp.StampType;
import com.hbm.port.item.oreproc2.OreProc2Registration;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import com.hbm.port.machine.foundry.CrucibleEntity;
import com.hbm.port.machine.foundry.CrucibleRecipe;
import com.hbm.port.machine.foundry.CrucibleRecipes;
import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.foundry.ItemMold;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.fluidutil.CompressorBlock;
import com.hbm.port.machine.fluidutil.CompressorNormalEntity;
import com.hbm.port.machine.fluidutil.CompressorRecipes;
import com.hbm.port.machine.fluidutil.CompressorRecipes.CompressorRecipe;
import com.hbm.port.machine.fluidutil.FluidUtilRegistration;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.machine.utilmachines.CombinationRecipe;
import com.hbm.port.machine.utilmachines.CombinationRecipes;
import com.hbm.port.machine.workshop.RotaryFurnaceBlock;
import com.hbm.port.machine.workshop.RotaryFurnaceEntity;
import com.hbm.port.machine.workshop.RotaryFurnaceRecipe;
import com.hbm.port.machine.workshop.RotaryFurnaceRecipes;
import com.hbm.port.machine.workshop.RotaryMaterial;
import com.hbm.port.machine.workshop.WorkshopIngredient;
import com.hbm.port.machine.workshop.WorkshopRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dedicated batch {@code recipeunblock1}: exact values for every recipe unblocked in this slice
 * (compressor 4, crucible 7, rotary furnace 11, press 11, anvil 35 + 2 recycling, combination 3,
 * drone 1), full count assertions, real machine spot-checks and the still-blocked absences.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RecipeUnblock1GameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final String[] NEW_ROTARY_IDS = {
            "steel_from_coke", "steel_from_fragments_and_coal", "steel_from_fragments_and_coke",
            "steel_from_fragments_coke_and_flux", "desh_from_lightoil", "weaponsteel_from_gas_coker",
            "saturnite_from_reformgas", "saturnite_from_reformgas_and_borax",
            "aluminium_from_sodium_aluminate", "aluminium_from_sodium_aluminate_and_flux",
            "titanium_from_tetrachloride"
    };

    private RecipeUnblock1GameTests() { }

    private static Item registryItem(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    private static Item hbm(String id) {
        return registryItem("hbm:" + id);
    }

    private static boolean missingItem(String id) {
        Item item = registryItem(id);
        return item == null || item == Items.AIR;
    }

    private static ItemStack stack(String id, int count) {
        return new ItemStack(registryItem(id), count);
    }

    private static boolean hasTagItem(String tagId, String itemId) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation(tagId));
        return new ItemStack(registryItem(itemId)).is(tag);
    }

    /// COMPRESSOR: exact values and machine operation.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void compressorAllFiveRecipesMatchOriginal(GameTestHelper helper) {
        if (CompressorRecipes.RECIPES.size() != 5 || CompressorRecipes.SKIPPED.length != 0) {
            helper.fail("Compressor table must hold 5 recipes and 0 skips, got "
                    + CompressorRecipes.RECIPES.size() + "/" + CompressorRecipes.SKIPPED.length);
            return;
        }
        if (!expectCompressor(helper, HbmFluids.PETROLEUM, 0, 2_000, HbmFluids.PETROLEUM, 2_000, 1, 20)
                || !expectCompressor(helper, HbmFluids.PETROLEUM, 1, 2_000, HbmFluids.LPG, 1_000, 0, 20)
                || !expectCompressor(helper, HbmFluids.BLOOD, 3, 1_000, HbmFluids.HEAVYOIL, 250, 0, 200)
                || !expectCompressor(helper, HbmFluids.PERFLUOROMETHYL, 0, 1_000, HbmFluids.PERFLUOROMETHYL, 1_000, 1, 50)
                || !expectCompressor(helper, HbmFluids.PERFLUOROMETHYL, 1, 1_000, HbmFluids.PERFLUOROMETHYL_COLD, 1_000, 0, 50)) {
            return;
        }
        if (CompressorRecipes.get(HbmFluids.BLOOD, 2) != null || CompressorRecipes.get(HbmFluids.LPG, 0) != null
                || CompressorRecipes.get(HbmFluids.HEAVYOIL, 0) != null || CompressorRecipes.get(HbmFluids.PERFLUOROMETHYL_COLD, 0) != null) {
            helper.fail("Compressor lookup invented an entry keyed by an output fluid or wrong pressure");
            return;
        }
        helper.succeed();
    }

    private static boolean expectCompressor(GameTestHelper helper, HbmFluid input, int pressure, int inputAmount,
            HbmFluid output, int outputAmount, int outputPressure, int duration) {
        CompressorRecipe recipe = CompressorRecipes.get(input, pressure);
        if (recipe == null || recipe.inputAmount() != inputAmount || recipe.outputType() != output
                || recipe.outputAmount() != outputAmount || recipe.outputPressure() != outputPressure
                || recipe.duration() != duration) {
            helper.fail("Compressor recipe " + input.getName() + "@" + pressure + " differs from the original");
            return false;
        }
        return true;
    }

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void compressorRunsEveryNewRecipeInMachine(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CORE);
        helper.getLevel().setBlockAndUpdate(pos, FluidUtilRegistration.MACHINE_COMPRESSOR.get().defaultBlockState()
                .setValue(CompressorBlock.FACING, Direction.NORTH));
        if (!(helper.getLevel().getBlockEntity(pos) instanceof CompressorNormalEntity compressor)) {
            helper.fail("Compressor core block entity missing");
            return;
        }
        // PETROLEUM@1 -> 2,000 mB to 1,000 mB LPG@0 in 20 ticks.
        resetCompressorTanks(compressor);
        compressor.tanks[0].withPressure(1);
        compressor.tanks[0].setTankType(HbmFluids.PETROLEUM);
        compressor.tanks[0].setFill(2_000);
        compressor.power = 100_000L;
        for (int i = 0; i < 20; i++) compressor.tick();
        if (compressor.tanks[0].getFill() != 0 || compressor.tanks[1].getTankType() != HbmFluids.LPG
                || compressor.tanks[1].getFill() != 1_000 || compressor.tanks[1].getPressure() != 0
                || compressor.power != 50_000L || compressor.progress != 0) {
            helper.fail("Compressor PETROLEUM@1 -> LPG@0 run is wrong: in=" + compressor.tanks[0].getFill()
                    + " out=" + compressor.tanks[1].getFill() + " type=" + compressor.tanks[1].getTankType().getName()
                    + " pressure=" + compressor.tanks[1].getPressure() + " power=" + compressor.power);
            return;
        }
        // BLOOD@3 -> 1,000 mB to 250 mB HEAVYOIL@0 in 200 ticks.
        resetCompressorTanks(compressor);
        compressor.tanks[0].withPressure(3);
        compressor.tanks[0].setTankType(HbmFluids.BLOOD);
        compressor.tanks[0].setFill(1_000);
        compressor.power = 1_000_000L;
        for (int i = 0; i < 200; i++) compressor.tick();
        if (compressor.tanks[0].getFill() != 0 || compressor.tanks[1].getTankType() != HbmFluids.HEAVYOIL
                || compressor.tanks[1].getFill() != 250 || compressor.tanks[1].getPressure() != 0
                || compressor.power != 500_000L || compressor.progress != 0) {
            helper.fail("Compressor BLOOD@3 -> HEAVYOIL@0 run is wrong");
            return;
        }
        // PERFLUOROMETHYL@0 -> 1,000 mB at pressure 1 in 50 ticks.
        resetCompressorTanks(compressor);
        compressor.tanks[0].withPressure(0);
        compressor.tanks[0].setTankType(HbmFluids.PERFLUOROMETHYL);
        compressor.tanks[0].setFill(1_000);
        compressor.power = 1_000_000L;
        for (int i = 0; i < 50; i++) compressor.tick();
        if (compressor.tanks[0].getFill() != 0 || compressor.tanks[1].getTankType() != HbmFluids.PERFLUOROMETHYL
                || compressor.tanks[1].getFill() != 1_000 || compressor.tanks[1].getPressure() != 1
                || compressor.power != 875_000L) {
            helper.fail("Compressor PERFLUOROMETHYL@0 -> @1 run is wrong");
            return;
        }
        // PERFLUOROMETHYL@1 -> 1,000 mB PERFLUOROMETHYL_COLD@0 in 50 ticks.
        resetCompressorTanks(compressor);
        compressor.tanks[0].withPressure(1);
        compressor.tanks[0].setTankType(HbmFluids.PERFLUOROMETHYL);
        compressor.tanks[0].setFill(1_000);
        compressor.power = 1_000_000L;
        for (int i = 0; i < 50; i++) compressor.tick();
        if (compressor.tanks[0].getFill() != 0 || compressor.tanks[1].getTankType() != HbmFluids.PERFLUOROMETHYL_COLD
                || compressor.tanks[1].getFill() != 1_000 || compressor.tanks[1].getPressure() != 0
                || compressor.power != 875_000L) {
            helper.fail("Compressor PERFLUOROMETHYL@1 -> PERFLUOROMETHYL_COLD@0 run is wrong");
            return;
        }
        helper.succeed();
    }

    private static void resetCompressorTanks(CompressorNormalEntity compressor) {
        for (int i = 0; i < 2; i++) {
            compressor.tanks[i].setTankType(HbmFluids.NONE);
            compressor.tanks[i].withPressure(i == 0 ? 0 : 1);
            compressor.tanks[i].setFill(0);
        }
        compressor.progress = 0;
    }

    /// CRUCIBLE: exact values and machine alloying.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void crucibleAllThirteenRecipesMatchOriginal(GameTestHelper helper) {
        if (CrucibleRecipes.ALL.size() != 13 || CrucibleRecipes.SKIPPED.length != 0 || CrucibleRecipes.GT6_ONLY.length != 3) {
            helper.fail("Crucible table must hold 13 recipes, 0 skips and 3 GT6-only rows, got "
                    + CrucibleRecipes.ALL.size() + "/" + CrucibleRecipes.SKIPPED.length + "/" + CrucibleRecipes.GT6_ONLY.length);
            return;
        }
        if (!expectCrucible(helper, "crucible.hematite", 6, "hbm:stone_resource_hematite",
                new Object[][]{{MoltenMaterials.HEMATITE, 144}, {MoltenMaterials.FLUX, 16}},
                new Object[][]{{MoltenMaterials.IRON, 72}, {MoltenMaterials.SLAG, 24}})) return;
        if (!expectCrucible(helper, "crucible.malachite", 6, "hbm:stone_resource_malachite",
                new Object[][]{{MoltenMaterials.MALACHITE, 144}, {MoltenMaterials.FLUX, 16}},
                new Object[][]{{MoltenMaterials.COPPER, 72}, {MoltenMaterials.SLAG, 24}})) return;
        if (!expectCrucible(helper, "crucible.cdalloy", 9, "hbm:ingot_cdalloy",
                new Object[][]{{MoltenMaterials.STEEL, 64}, {MoltenMaterials.CADMIUM, 8}},
                new Object[][]{{MoltenMaterials.CDALLOY, 72}})) return;
        if (!expectCrucible(helper, "crucible.abronze", 9, "hbm:ingot_arsenic_bronze",
                new Object[][]{{MoltenMaterials.COPPER, 64}, {MoltenMaterials.ARSENIC, 8}, {MoltenMaterials.FLUX, 24}},
                new Object[][]{{MoltenMaterials.ABRONZE, 72}, {MoltenMaterials.SLAG, 24}})) return;
        if (!expectCrucible(helper, "crucible.cmb", 3, "hbm:ingot_combine_steel",
                new Object[][]{{MoltenMaterials.MAGTUNG, 48}, {MoltenMaterials.MUD, 24}},
                new Object[][]{{MoltenMaterials.CMB, 72}})) return;
        if (!expectCrucible(helper, "crucible.magtung", 3, "hbm:ingot_magnetized_tungsten",
                new Object[][]{{MoltenMaterials.TUNGSTEN, 72}, {MoltenMaterials.SCHRABIDIUM, 8}},
                new Object[][]{{MoltenMaterials.MAGTUNG, 72}})) return;
        if (!expectCrucible(helper, "crucible.bscco", 3, "hbm:ingot_bscco",
                new Object[][]{{MoltenMaterials.BISMUTH, 16}, {MoltenMaterials.STRONTIUM, 16},
                        {MoltenMaterials.CALCIUM, 16}, {MoltenMaterials.COPPER, 24}},
                new Object[][]{{MoltenMaterials.BSCCO, 72}})) return;
        for (String gt6 : CrucibleRecipes.GT6_ONLY) {
            if (CrucibleRecipes.byName(gt6) != null) {
                helper.fail("GT6-only crucible row must stay unregistered: " + gt6);
                return;
            }
        }
        helper.succeed();
    }

    private static boolean expectCrucible(GameTestHelper helper, String name, int frequency, String iconId,
            Object[][] inputs, Object[][] outputs) {
        CrucibleRecipe recipe = CrucibleRecipes.byName(name);
        if (recipe == null) { helper.fail("Missing crucible recipe " + name); return false; }
        if (!recipe.name.equals(name) || recipe.frequency != frequency || !recipe.icon.is(registryItem(iconId))) {
            helper.fail("Crucible recipe " + name + " name/frequency/icon differ from the original");
            return false;
        }
        if (!expectMolten(helper, name + " input", recipe.input, inputs) || !expectMolten(helper, name + " output", recipe.output, outputs)) {
            return false;
        }
        return true;
    }

    private static boolean expectMolten(GameTestHelper helper, String label, MoltenStack[] stacks, Object[][] expected) {
        if (stacks.length != expected.length) {
            helper.fail(label + " has " + stacks.length + " stacks instead of " + expected.length);
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (stacks[i].material != expected[i][0] || stacks[i].amount != (Integer) expected[i][1]) {
                helper.fail(label + " stack " + i + " is " + stacks[i].material.name() + " x" + stacks[i].amount
                        + " instead of " + ((com.hbm.port.machine.foundry.MoltenMaterial) expected[i][0]).name() + " x" + expected[i][1]);
                return false;
            }
        }
        return true;
    }

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void crucibleConvertsCdAlloyInMachine(GameTestHelper helper) {
        helper.startSequence()
                .thenExecute(() -> {
                    helper.setBlock(CORE, FoundryRegistration.MACHINE_CRUCIBLE);
                    CrucibleEntity crucible = (CrucibleEntity) helper.getBlockEntity(CORE);
                    if (crucible == null) { helper.fail("Crucible block entity missing"); return; }
                    crucible.setRecipe("crucible.cdalloy");
                    crucible.addToStack(crucible.recipeStack, new MoltenStack(MoltenMaterials.STEEL, 64));
                    crucible.addToStack(crucible.recipeStack, new MoltenStack(MoltenMaterials.CADMIUM, 8));
                })
                .thenIdle(12)
                .thenExecute(() -> {
                    CrucibleEntity crucible = (CrucibleEntity) helper.getBlockEntity(CORE);
                    if (crucible == null) { helper.fail("Crucible disappeared"); return; }
                    int cdalloy = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.CDALLOY);
                    int steel = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.STEEL);
                    int cadmium = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.CADMIUM);
                    if (cdalloy != 72 || steel != 0 || cadmium != 0) {
                        helper.fail("Crucible cdalloy conversion produced " + cdalloy + " CDALLOY with "
                                + steel + " STEEL and " + cadmium + " CADMIUM left");
                        return;
                    }
                    helper.succeed();
                });
    }

    /// ROTARY FURNACE: exact 13-entry table and machine operation.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void rotaryAllThirteenRecipesMatchOriginal(GameTestHelper helper) {
        if (RotaryFurnaceRecipes.all(helper.getLevel()).size() != 13) {
            helper.fail("Expected 13 rotary recipes, got " + RotaryFurnaceRecipes.all(helper.getLevel()).size());
            return;
        }
        if (!expectRotary(helper, "steel_from_iron", RotaryMaterial.STEEL, 72, 100, 100, null, 0,
                new Object[][]{{"tag", "forge:ingots/iron", 1}, {"tag", "forge:gems/coal", 1}})) return;
        if (!expectRotary(helper, "steel_from_coke", RotaryMaterial.STEEL, 72, 100, 100, null, 0,
                new Object[][]{{"tag", "forge:ingots/iron", 1}, {"tag", "forge:gems/coke", 1}})) return;
        if (!expectRotary(helper, "steel_from_fragments_and_coal", RotaryMaterial.STEEL, 144, 200, 25, null, 0,
                new Object[][]{{"item", "hbm:bedrock_ore_fragment_iron", 9}, {"tag", "forge:gems/coal", 1}})) return;
        if (!expectRotary(helper, "steel_from_fragments_and_coke", RotaryMaterial.STEEL, 144, 200, 25, null, 0,
                new Object[][]{{"item", "hbm:bedrock_ore_fragment_iron", 9}, {"tag", "forge:gems/coke", 1}})) return;
        if (!expectRotary(helper, "steel_from_fragments_coke_and_flux", RotaryMaterial.STEEL, 288, 400, 25, null, 0,
                new Object[][]{{"item", "hbm:bedrock_ore_fragment_iron", 9}, {"tag", "forge:gems/coke", 1},
                        {"item", "hbm:powder_flux", 1}})) return;
        if (!expectRotary(helper, "desh_from_lightoil", RotaryMaterial.DESH, 72, 100, 200, HbmFluids.LIGHTOIL, 100,
                new Object[][]{{"item", "hbm:powder_desh_ready", 1}})) return;
        if (!expectRotary(helper, "gunmetal_from_copper", RotaryMaterial.GUNMETAL, 288, 200, 100, null, 0,
                new Object[][]{{"item", "hbm:ingot_copper", 3}, {"item", "hbm:ingot_aluminium", 1}})) return;
        if (!expectRotary(helper, "weaponsteel_from_gas_coker", RotaryMaterial.WEAPONSTEEL, 72, 200, 400,
                HbmFluids.GAS_COKER, 100,
                new Object[][]{{"tag", "forge:ingots/steel", 1}, {"item", "hbm:powder_flux", 2}})) return;
        if (!expectRotary(helper, "saturnite_from_reformgas", RotaryMaterial.SATURNITE, 144, 200, 400,
                HbmFluids.REFORMGAS, 250,
                new Object[][]{{"item", "hbm:powder_dura_steel", 4}, {"tag", "forge:dusts/copper", 1}})) return;
        if (!expectRotary(helper, "saturnite_from_reformgas_and_borax", RotaryMaterial.SATURNITE, 288, 200, 300,
                HbmFluids.REFORMGAS, 250,
                new Object[][]{{"item", "hbm:powder_dura_steel", 4}, {"tag", "forge:dusts/copper", 1},
                        {"item", "hbm:powder_borax", 1}})) return;
        if (!expectRotary(helper, "aluminium_from_sodium_aluminate", RotaryMaterial.ALUMINIUM, 144, 100, 400,
                HbmFluids.SODIUM_ALUMINATE, 150, new Object[][]{})) return;
        if (!expectRotary(helper, "aluminium_from_sodium_aluminate_and_flux", RotaryMaterial.ALUMINIUM, 216, 40, 200,
                HbmFluids.SODIUM_ALUMINATE, 150,
                new Object[][]{{"item", "hbm:powder_flux", 2}})) return;
        if (!expectRotary(helper, "titanium_from_tetrachloride", RotaryMaterial.TITANIUM, 288, 40, 100,
                HbmFluids.TITANIUM_TETRACHLORIDE, 1_000,
                new Object[][]{{"item", "hbm:powder_flux", 1}})) return;

        if (RotaryMaterial.byName("Aluminum") != RotaryMaterial.ALUMINIUM || RotaryMaterial.ALUMINIUM.id() != 1300
                || RotaryMaterial.ALUMINIUM.moltenColor() != 0xD0B8EB
                || RotaryMaterial.byName("Titanium") != RotaryMaterial.TITANIUM || RotaryMaterial.TITANIUM.id() != 2200
                || RotaryMaterial.TITANIUM.moltenColor() != 0xA99E79) {
            helper.fail("RotaryMaterial Aluminum/Titanium ids or colours differ from Mats");
            return;
        }
        for (String name : NEW_ROTARY_IDS) {
            if (RotaryFurnaceRecipes.byId(helper.getLevel(), new ResourceLocation("hbm:rotary_furnace/" + name)) == null) {
                helper.fail("Missing transcribed rotary recipe " + name);
                return;
            }
        }
        if (!hasTagItem("forge:gems/coke", "hbm:coke_coal") || !hasTagItem("forge:gems/coke", "hbm:coke_lignite")
                || !hasTagItem("forge:gems/coke", "hbm:coke_petroleum")
                || hasTagItem("forge:gems/coke", "minecraft:coal")) {
            helper.fail("forge:gems/coke tag does not match exactly the three coke items");
            return;
        }
        helper.succeed();
    }

    private static boolean expectRotary(GameTestHelper helper, String name, RotaryMaterial material, int amount,
            int duration, int steam, HbmFluid fluid, int fluidAmount, Object[][] ingredients) {
        RotaryFurnaceRecipe recipe = RotaryFurnaceRecipes.byId(helper.getLevel(),
                new ResourceLocation("hbm:rotary_furnace/" + name));
        if (recipe == null) { helper.fail("Missing rotary recipe " + name); return false; }
        if (recipe.output() != material || recipe.outputAmount() != amount || recipe.duration() != duration
                || recipe.steam() != steam || recipe.fluid() != fluid || recipe.fluidAmount() != fluidAmount) {
            helper.fail("Rotary recipe " + name + " values differ from the original");
            return false;
        }
        if (recipe.ingredients().size() != ingredients.length) {
            helper.fail("Rotary recipe " + name + " ingredient count differs");
            return false;
        }
        for (int i = 0; i < ingredients.length; i++) {
            String kind = (String) ingredients[i][0];
            String value = (String) ingredients[i][1];
            int count = (Integer) ingredients[i][2];
            WorkshopIngredient actual = recipe.ingredients().get(i);
            if (actual.count() != count) { helper.fail("Rotary recipe " + name + " ingredient " + i + " count differs"); return false; }
            if (kind.equals("item")) {
                Item item = registryItem(value);
                if (item == null || !actual.ingredient().test(new ItemStack(item))) {
                    helper.fail("Rotary recipe " + name + " ingredient " + i + " does not accept " + value);
                    return false;
                }
            } else {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation(value));
                var items = ForgeRegistries.ITEMS.tags().getTag(tag);
                if (items.isEmpty()) { helper.fail("Rotary recipe " + name + " tag " + value + " is empty"); return false; }
                for (Item item : items) {
                    if (!actual.ingredient().test(new ItemStack(item))) {
                        helper.fail("Rotary recipe " + name + " misses tag member " + item);
                        return false;
                    }
                }
            }
            if (actual.ingredient().test(new ItemStack(Items.DIRT))) {
                helper.fail("Rotary recipe " + name + " accepts dirt");
                return false;
            }
        }
        return true;
    }

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void rotaryRunsFragmentRecipeInMachine(GameTestHelper helper) {
        RotaryFurnaceEntity furnace = buildRotary(helper);
        if (furnace == null) { helper.fail("Rotary furnace block entity missing"); return; }
        Item fragment = hbm("bedrock_ore_fragment_iron");
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_1, new ItemStack(fragment, 9));
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_2, new ItemStack(Items.COAL, 1));
        furnace.tanks[1].setFill(12_000);
        furnace.burnTime = 10_000;
        furnace.maxBurnTime = 10_000;
        furnace.burnHeat = 1.0D;
        int ticks = 0;
        while (furnace.outputMaterial == null && ticks < 210) {
            furnace.tick();
            ticks++;
        }
        if (furnace.outputMaterial != RotaryMaterial.STEEL || furnace.outputAmount != 144
                || furnace.getItem(RotaryFurnaceEntity.SLOT_INPUT_1).getCount() != 0
                || furnace.getItem(RotaryFurnaceEntity.SLOT_INPUT_2).getCount() != 0
                || ticks < 200 || ticks > 206) {
            helper.fail("Rotary fragment/coal recipe did not produce 144 Steel in ~200 ticks: ticks=" + ticks
                    + " output=" + furnace.outputMaterial + " x" + furnace.outputAmount);
            return;
        }
        if (furnace.tanks[1].getFill() >= 12_000 || furnace.tanks[2].getFill() <= 0) {
            helper.fail("Rotary fragment/coal recipe did not consume 25 steam/tick and return spent steam");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void rotaryRunsFluidOnlyAluminiumRecipe(GameTestHelper helper) {
        RotaryFurnaceEntity furnace = buildRotary(helper);
        if (furnace == null) { helper.fail("Rotary furnace block entity missing"); return; }
        furnace.tanks[0].setTankType(HbmFluids.SODIUM_ALUMINATE);
        furnace.tanks[0].setFill(150);
        furnace.burnTime = 10_000;
        furnace.maxBurnTime = 10_000;
        furnace.burnHeat = 1.0D;
        int ticks = 0;
        // 400 steam per tick exceeds the 12,000 mB tank and 120 mB spent tank; continuous duct supply is simulated.
        while (furnace.outputMaterial == null && ticks < 110) {
            furnace.tanks[1].setFill(12_000);
            furnace.tanks[2].setFill(0);
            furnace.tick();
            ticks++;
        }
        if (furnace.outputMaterial != RotaryMaterial.ALUMINIUM || furnace.outputAmount != 144
                || furnace.tanks[0].getFill() != 0 || ticks != 101) {
            helper.fail("Rotary fluid-only aluminium recipe did not convert 150 mB SODIUM_ALUMINATE into 144 Aluminum in 101 ticks (100 duration + float boundary): ticks="
                    + ticks + " output=" + furnace.outputMaterial + " x" + furnace.outputAmount + " fluid=" + furnace.tanks[0].getFill());
            return;
        }
        helper.succeed();
    }

    private static RotaryFurnaceEntity buildRotary(GameTestHelper helper) {
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(CORE),
                WorkshopRegistration.ROTARY_FURNACE.get().defaultBlockState().setValue(RotaryFurnaceBlock.FACING, Direction.NORTH));
        return helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof RotaryFurnaceEntity furnace ? furnace : null;
    }

    /// PRESS: exact new rows, counts and blocked rows.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void pressRecipesAndCountsMatchOriginal(GameTestHelper helper) {
        if (PressRecipes.recipeCount() != 40 || PressRecipes.recipeCount(StampType.FLAT) != 11
                || PressRecipes.recipeCount(StampType.PLATE) != 13 || PressRecipes.recipeCount(StampType.WIRE) != 11
                || PressRecipes.recipeCount(StampType.CIRCUIT) != 1 || PressRecipes.recipeCount(StampType.C9) != 2
                || PressRecipes.recipeCount(StampType.C50) != 2 || PressRecipes.recipeCount(StampType.PRINTING1) != 0
                || PressRecipes.recipeCount(StampType.PRINTING8) != 0) {
            helper.fail("Press counts differ: total=" + PressRecipes.recipeCount());
            return;
        }
        ItemStack flat = new ItemStack(HbmStamps.STAMP_STONE_FLAT.get());
        ItemStack plate = new ItemStack(HbmStamps.STAMP_IRON_PLATE.get());
        if (!expectPress(helper, "hbm:biomass", flat, "hbm:biomass_compressed")
                || !expectPress(helper, "hbm:coke_coal", flat, "hbm:ingot_graphite")
                || !expectPress(helper, "hbm:coke_lignite", flat, "hbm:ingot_graphite")
                || !expectPress(helper, "hbm:coke_petroleum", flat, "hbm:ingot_graphite")
                || !expectPress(helper, "minecraft:jungle_log", flat, "hbm:ball_resin")
                || !expectPress(helper, "minecraft:iron_ingot", plate, "hbm:plate_iron")
                || !expectPress(helper, "minecraft:gold_ingot", plate, "hbm:plate_gold")
                || !expectPress(helper, "hbm:ingot_dura_steel", plate, "hbm:plate_dura_steel")
                || !expectPress(helper, "hbm:ingot_combine_steel", plate, "hbm:plate_combine_steel")
                || !expectPress(helper, "hbm:ingot_gunmetal", plate, "hbm:plate_gunmetal")
                || !expectPress(helper, "hbm:ingot_weaponsteel", plate, "hbm:plate_weaponsteel")
                || !expectPress(helper, "hbm:ingot_saturnite", plate, "hbm:plate_saturnite")
                || !expectPress(helper, "hbm:ingot_schrabidium", plate, "hbm:plate_schrabidium")) {
            return;
        }
        if (!PressRecipes.getOutput(new ItemStack(Items.COAL), flat).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(Items.OAK_LOG), flat).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(Items.PAPER), flat).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(Items.DIRT), plate).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(hbm("ingot_bakelite")), plate).isEmpty()) {
            helper.fail("Press matcher accepted a blocked or wrong input");
            return;
        }
        // Skipped rows have no items: meteorite_sword_reforged, briquette, casing, page_of_*.
        for (String id : new String[]{"hbm:briquette", "hbm:casing", "hbm:page_of_"}) {
            if (!missingItem(id)) { helper.fail("Still-skipped press blocker unexpectedly exists: " + id); return; }
        }
        helper.succeed();
    }

    private static boolean expectPress(GameTestHelper helper, String inputId, ItemStack stamp, String outputId) {
        ItemStack output = PressRecipes.getOutput(stack(inputId, 1), stamp);
        if (!output.is(registryItem(outputId)) || output.getCount() != 1) {
            helper.fail("Press recipe " + inputId + " -> " + outputId + " is missing or has the wrong count");
            return false;
        }
        return true;
    }

    /// ANVIL: new construction/recycling rows, counts and still-skipped absences.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void anvilAddedRecipesMatchOriginal(GameTestHelper helper) {
        if (AnvilRecipes.getConstruction().size() != 170) {
            helper.fail("Expected 170 anvil construction recipes, got " + AnvilRecipes.getConstruction().size());
            return;
        }
        if (!expectPlate(helper, "forge:ingots/durasteel", "hbm:ingot_dura_steel", "hbm:plate_dura_steel")
                || !expectPlate(helper, null, "hbm:ingot_combine_steel", "hbm:plate_combine_steel")
                || !expectPlate(helper, null, "hbm:ingot_gunmetal", "hbm:plate_gunmetal")
                || !expectPlate(helper, null, "hbm:ingot_schrabidium", "hbm:plate_schrabidium")
                || !expectPlate(helper, null, "hbm:ingot_weaponsteel", "hbm:plate_weaponsteel")
                || !expectPlate(helper, "forge:ingots/saturnite", "hbm:ingot_saturnite", "hbm:plate_saturnite")) {
            return;
        }
        if (!expectAnvil(helper, "hbm:depth_dnt", 1, 1916169, OverlayType.CONSTRUCTION, new Object[][]{
                {"item", "hbm:ingot_dineutronium", 4}, {"item", "hbm:depth_brick", 1}})) return;
        if (!expectAnvil(helper, "hbm:machine_arc_welder", 1, 2, OverlayType.CONSTRUCTION, new Object[][]{
                {"tag", "forge:plates/cast_steel", 4}, {"tag", "forge:ingots/tungsten", 8},
                {"item", "hbm:machine_transformer", 1}, {"item", "hbm:arc_electrode", 2}})) return;
        if (!expectAnvil(helper, "hbm:substation", 2, 2, OverlayType.CONSTRUCTION, new Object[][]{
                {"tag", "hbm:machines3_concrete", 8}, {"tag", "forge:ingots/steel", 8},
                {"item", "hbm:plate_polymer", 12}, {"item", "hbm:coil_copper", 8}})) return;
        if (!expectAnvil(helper, "hbm:chimney_industrial", 1, 3, OverlayType.CONSTRUCTION, new Object[][]{
                {"tag", "forge:plates/steel", 16}, {"tag", "hbm:machines3_concrete", 64},
                {"item", "hbm:steel_grate", 4}, {"item", "hbm:filter_coal", 4}})) return;
        if (!expectAnvil(helper, "hbm:vitrified_barrel", 1, 3, OverlayType.CONSTRUCTION, new Object[][]{
                {"item", "hbm:tank_steel", 1}, {"tag", "forge:plates/lead", 2},
                {"item", "hbm:nuclear_waste_vitrified", 10}})) return;
        if (!expectAnvil(helper, "hbm:plate_armor_lunar", 1, 4, OverlayType.CONSTRUCTION, new Object[][]{
                {"item", "hbm:plate_weaponsteel", 4}, {"item", "hbm:ingot_starmetal", 1},
                {"tag", "forge:wires/fine/magnetizedtungsten", 8}})) return;
        if (!expectAnvil(helper, "hbm:missile_doomsday", 1, 5, OverlayType.CONSTRUCTION, new Object[][]{
                {"item", "hbm:missile_doomsday_rusted", 1}, {"tag", "forge:ingots/hardplastic", 8},
                {"tag", "forge:plates/welded/aluminum", 2}, {"item", "hbm:billet_pu239", 3}})) return;
        if (!hasTagItem("forge:ingots/hardplastic", "hbm:ingot_pc")
                || !hasTagItem("forge:ingots/hardplastic", "hbm:ingot_pvc")
                || hasTagItem("forge:ingots/hardplastic", "hbm:ingot_polymer")) {
            helper.fail("forge:ingots/hardplastic tag is not exactly PC + PVC");
            return;
        }
        // Vitrified barrel recycling.
        AnvilConstructionRecipe barrel = findRecycling(hbm("vitrified_barrel"));
        if (barrel == null || barrel.tierLower != 3 || !hasOutput(barrel, "hbm:tank_steel", 1, 1F)
                || !hasOutput(barrel, "hbm:plate_lead", 2, 1F)
                || !hasOutput(barrel, "hbm:nuclear_waste_vitrified", 10, 1F) || barrel.output.size() != 3) {
            helper.fail("Vitrified barrel recycling is missing or wrong");
            return;
        }
        // RBMK storage recycling.
        AnvilConstructionRecipe storage = findRecycling(hbm("rbmk_storage"));
        if (storage == null || storage.tierLower != 4 || !hasOutput(storage, "hbm:rbmk_blank", 1, 1F)
                || !hasOutput(storage, "hbm:crate_steel", 2, 1F) || storage.output.size() != 2) {
            helper.fail("RBMK storage recycling is missing or wrong");
            return;
        }
        // Twenty siren track construction recipes, metadata order HATCH..RAZORTRAIN.
        List<String> sirens = Machines7Registration.sirenTrackIds();
        if (sirens.size() != 20 || !sirens.get(0).equals("siren_track_hatch")
                || !sirens.get(19).equals("siren_track_razortrain")) {
            helper.fail("Siren track id order differs from Track.values()");
            return;
        }
        for (String siren : sirens) {
            if (!expectAnvil(helper, "hbm:" + siren, 1, 2, OverlayType.CONSTRUCTION, new Object[][]{
                    {"tag", "forge:plates/steel", 1}, {"item", "hbm:plate_polymer", 1}})) return;
        }
        // PropRecycling rows added with the same slice (appended machine recycling list).
        if (!expectAvailableRecycling(helper, "hbm:radiorec", 2, new Object[][]{
                {"hbm:plate_steel", 4, 1F}, {"hbm:wire_fine_copper", 1, 1F},
                {"hbm:circuit_vacuum_tube", 1, 0.5F}, {"hbm:ingot_polymer", 1, 0.25F}})) return;
        if (!expectAvailableRecycling(helper, "hbm:tape_recorder", 2, new Object[][]{
                {"hbm:ingot_steel", 1, 1F}, {"hbm:ingot_tungsten", 1, 0.25F}})) return;
        helper.succeed();
    }

    private static boolean expectPlate(GameTestHelper helper, String tag, String ingotId, String plateId) {
        AnvilConstructionRecipe recipe = findSingleOutput(registryItem(plateId), 1);
        if (recipe == null || recipe.tierLower != 3 || recipe.tierUpper != -1
                || recipe.getOverlay() != OverlayType.SMITHING || recipe.input.size() != 1) {
            helper.fail("Anvil ingot-to-plate recipe for " + plateId + " is missing or has wrong tier/overlay");
            return false;
        }
        ItemStack ingot = stack(ingotId, 1);
        AnvilIngredient ingredient = recipe.input.get(0);
        if (ingredient.stacksize != 1 || !ingredient.matches(ingot) || ingredient.matches(new ItemStack(Items.DIRT))) {
            helper.fail("Anvil ingot-to-plate recipe for " + plateId + " has wrong input");
            return false;
        }
        if (tag != null && !ingot.is(TagKey.create(Registries.ITEM, new ResourceLocation(tag)))) {
            helper.fail(ingotId + " is not in " + tag);
            return false;
        }
        return true;
    }

    private static boolean expectAnvil(GameTestHelper helper, String outputId, int count, int tier, OverlayType overlay,
            Object[][] ingredients) {
        AnvilConstructionRecipe recipe = findSingleOutput(registryItem(outputId), count);
        if (recipe == null) { helper.fail("Missing anvil construction recipe for " + outputId); return false; }
        if (recipe.tierLower != tier || recipe.tierUpper != -1 || recipe.getOverlay() != overlay) {
            helper.fail("Anvil recipe " + outputId + " tier/overlay wrong: tier=" + recipe.tierLower + " overlay=" + recipe.getOverlay());
            return false;
        }
        if (recipe.input.size() != ingredients.length) {
            helper.fail("Anvil recipe " + outputId + " has " + recipe.input.size() + " inputs instead of " + ingredients.length);
            return false;
        }
        boolean[] claimed = new boolean[recipe.input.size()];
        for (Object[] row : ingredients) {
            String kind = (String) row[0];
            String value = (String) row[1];
            int countNeeded = (Integer) row[2];
            boolean found = false;
            for (int i = 0; i < recipe.input.size(); i++) {
                if (claimed[i]) continue;
                AnvilIngredient ingredient = recipe.input.get(i);
                if (ingredient.stacksize != countNeeded) continue;
                ItemStack sample = kind.equals("item") ? stack(value, 1) : firstTagItem(value);
                if (sample.isEmpty() || !ingredient.matches(sample) || ingredient.matches(new ItemStack(Items.DIRT))) continue;
                claimed[i] = true;
                found = true;
                break;
            }
            if (!found) {
                helper.fail("Anvil recipe " + outputId + " misses ingredient " + kind + " " + value + " x" + countNeeded);
                return false;
            }
        }
        return true;
    }

    private static ItemStack firstTagItem(String tagId) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation(tagId));
        var items = ForgeRegistries.ITEMS.tags().getTag(tag);
        return items.isEmpty() ? ItemStack.EMPTY : new ItemStack(items.iterator().next());
    }

    private static AnvilConstructionRecipe findSingleOutput(Item item, int count) {
        if (item == null) return null;
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(item)
                    && recipe.output.get(0).stack.getCount() == count) return recipe;
        }
        return null;
    }

    private static AnvilConstructionRecipe findRecycling(Item input) {
        if (input == null) return null;
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.input.size() == 1 && recipe.input.get(0).stacksize == 1
                    && recipe.input.get(0).matches(new ItemStack(input)) && recipe.getOverlay() == OverlayType.RECYCLING) {
                return recipe;
            }
        }
        return null;
    }

    private static boolean hasOutput(AnvilConstructionRecipe recipe, String itemId, int count, float chance) {
        Item item = registryItem(itemId);
        if (item == null) return false;
        for (AnvilOutput output : recipe.output) {
            if (output.stack.is(item) && output.stack.getCount() == count && Math.abs(output.chance - chance) < 1e-5F) return true;
        }
        return false;
    }

    private static boolean expectAvailableRecycling(GameTestHelper helper, String inputId, int tier, Object[][] outputs) {
        Item input = registryItem(inputId);
        if (input == null) { helper.fail("Missing recycling input item " + inputId); return false; }
        AnvilConstructionRecipe recipe = null;
        for (AnvilConstructionRecipe candidate : AnvilRecipes.availableRecipes()) {
            if (candidate.input.size() == 1 && candidate.input.get(0).stacksize == 1
                    && candidate.input.get(0).matches(new ItemStack(input)) && candidate.getOverlay() == OverlayType.RECYCLING) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null || recipe.tierLower != tier || recipe.output.size() != outputs.length) {
            helper.fail("Available recycling recipe for " + inputId + " is missing or has wrong tier/output count");
            return false;
        }
        boolean[] claimed = new boolean[recipe.output.size()];
        for (Object[] row : outputs) {
            String itemId = (String) row[0];
            int count = (Integer) row[1];
            float chance = (Float) row[2];
            Item item = registryItem(itemId);
            boolean found = false;
            for (int i = 0; i < recipe.output.size(); i++) {
                if (claimed[i]) continue;
                AnvilOutput out = recipe.output.get(i);
                if (out.stack.is(item) && out.stack.getCount() == count && Math.abs(out.chance - chance) < 1e-5F) {
                    claimed[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) { helper.fail("Available recycling recipe for " + inputId + " misses " + itemId + " x" + count + " @" + chance); return false; }
        }
        return true;
    }

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void anvilStillBlockedRowsStayAbsent(GameTestHelper helper) {
        for (String absent : new String[]{"hbm:fusion_core"}) {
            if (missingItem(absent)) {
                helper.fail("Anvil item was expected to exist: " + absent);
                return;
            }
        }
        // The loot2 slice restored all four ammo stamps (C9/C50 + desh), so those anvil rows are no longer blocked.
        for (String present : new String[]{"hbm:stamp_9", "hbm:stamp_50", "hbm:stamp_desh_9", "hbm:stamp_desh_50"}) {
            if (missingItem(present)) {
                helper.fail("Expected loot2 ammo stamp missing: " + present);
                return;
            }
        }
        for (int mold : new int[]{16, 17, 22, 23, 24, 25, 26, 27, 28}) {
            if (ItemMold.moldById(mold) != null) {
                helper.fail("Still-blocked mold variant unexpectedly exists: " + mold);
                return;
            }
        }
        // fau armor plate and deuterium tower outputs exist but stay absent (missing meteorite ingot / fluid dict).
        Item fau = hbm("plate_armor_fau");
        Item tower = hbm("machine_deuterium_tower");
        if (fau == null || fau == Items.AIR || tower == null || tower == Items.AIR) {
            helper.fail("Expected existing blocked output items plate_armor_fau / machine_deuterium_tower");
            return;
        }
        boolean fauRecipe = false;
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            for (AnvilOutput output : recipe.output) {
                if (output.stack.is(tower)) {
                    helper.fail("Blocked anvil recipe was invented for " + output.stack);
                    return;
                }
                if (output.stack.is(fau)) fauRecipe = true;
            }
        }
        if (!fauRecipe) { helper.fail("plate_armor_fau anvil recipe was not ported by miscitems1"); return; }
        // Toaster recycling came back with fusion_core: all three toasters have a recycling row.
        for (String id : new String[]{"deco_toaster", "deco_toaster_steel", "deco_toaster_wood"}) {
            Item toaster = hbm(id);
            if (toaster == null || toaster == Items.AIR) { helper.fail(id + " block item missing"); return; }
            boolean found = false;
            for (AnvilConstructionRecipe recipe : AnvilRecipes.availableRecipes()) {
                if (recipe.input.size() == 1 && recipe.input.get(0).matches(new ItemStack(toaster))) found = true;
            }
            if (!found) { helper.fail(id + " recycling is missing"); return; }
        }
        helper.succeed();
    }

    /// COMBINATION OVEN: three oil tar rows and briquette skips.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void combinationTarRecipesMatchOriginal(GameTestHelper helper) {
        if (CombinationRecipes.count() != 53) {
            helper.fail("Expected 53 combination recipes, got " + CombinationRecipes.count());
            return;
        }
        if (!expectCombination(helper, "hbm:oil_tar_crack", "hbm:coke_petroleum")
                || !expectCombination(helper, "hbm:oil_tar_coal", "hbm:coke_coal")
                || !expectCombination(helper, "hbm:oil_tar_wood", "hbm:coke_coal")
                || !expectCombination(helper, "hbm:oil_tar", "hbm:coke_petroleum")) return;
        if (!missingItem("hbm:briquette")) {
            helper.fail("legacy unflattened briquette id must stay absent alongside the new briquette_* items");
            return;
        }
        helper.succeed();
    }

    private static boolean expectCombination(GameTestHelper helper, String inputId, String outputId) {
        CombinationRecipe recipe = CombinationRecipes.find(stack(inputId, 1));
        if (recipe == null || !recipe.exact() || !recipe.hasOutput() || recipe.hasFluid()
                || !recipe.output().is(registryItem(outputId)) || recipe.output().getCount() != 1) {
            helper.fail("Combination recipe " + inputId + " -> " + outputId + " is missing or wrong");
            return false;
        }
        return true;
    }

    /// DRONE: base PATROL crafting recipe (2 drones) restored.

    @GameTest(template = "empty", batch = "recipeunblock1")
    public static void droneBasePatrolRecipeCraftsTwoDrones(GameTestHelper helper) {
        var found = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "drone_patrol"))
                .orElse(null);
        if (!(found instanceof CraftingRecipe recipe)) {
            helper.fail("Missing hbm:drone_patrol crafting recipe");
            return;
        }
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        ItemStack plastic = new ItemStack(hbm("ingot_polymer"));
        grid.setItem(1, plastic);
        grid.setItem(3, new ItemStack(hbm("pipes_steel")));
        grid.setItem(4, new ItemStack(hbm("circuit_vacuum_tube")));
        grid.setItem(5, new ItemStack(hbm("pipes_steel")));
        grid.setItem(7, new ItemStack(hbm("shell_steel")));
        ItemStack result = recipe.assemble(grid, helper.getLevel().registryAccess());
        if (!recipe.matches(grid, helper.getLevel()) || !result.is(hbm("drone")) || result.getCount() != 2) {
            helper.fail("hbm:drone_patrol did not craft 2 drones from the original pattern");
            return;
        }
        grid.setItem(1, new ItemStack(hbm("ingot_bakelite")));
        if (!recipe.matches(grid, helper.getLevel())) {
            helper.fail("hbm:drone_patrol does not accept bakelite in forge:ingots/plastic");
            return;
        }
        grid.setItem(1, new ItemStack(Items.IRON_INGOT));
        if (recipe.matches(grid, helper.getLevel())) {
            helper.fail("hbm:drone_patrol accepted an iron ingot instead of any plastic ingot");
            return;
        }
        helper.succeed();
    }
}
