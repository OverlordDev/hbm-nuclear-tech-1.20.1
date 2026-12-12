package com.hbm.port.recipe;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Second chemical plant recipe audit: every {@code ChemicalPlantRecipes} entry that the current
 * item and fluid set unblocks. The table below is the authoritative copy of the original
 * {@code chem.asphalt} entry; {@code merge/chem2/NOTES.md} repeats it together with the remaining
 * skip list and the blocker of every skipped id.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChemicalPlantAudit2GameTests {
    /** Closest skipped entry: only the {@code anyTar} input is missing, so it proves the skip list is live. */
    private static final String TARSAND = "chem.tarsand";
    /** Another skipped entry whose block output exists but whose cement input does not. */
    private static final String CONCRETE = "chem.concrete";

    private record ItemSpec(String[] ids, int count) { }
    private record FluidSpec(String fluid, int amount, int pressure) { }

    private record Case(String id, String name, int duration, long power, ItemSpec[] inputs,
                        FluidSpec[] fluidInputs, ItemSpec[] outputs, FluidSpec[] fluidOutputs) { }

    private static Case[] cases() {
        return new Case[]{
                // ChemicalPlantRecipes chem.asphalt: setup(100, 100), gravel 2 + sand 6 + 1000 mB BITUMEN -> 16 asphalt.
                new Case("hbm:chemical_plant/chem_asphalt", "chem.asphalt", 100, 100L,
                        new ItemSpec[]{new ItemSpec(new String[]{"minecraft:gravel"}, 2),
                                new ItemSpec(new String[]{"minecraft:sand", "minecraft:red_sand"}, 6)},
                        new FluidSpec[]{new FluidSpec("BITUMEN", 1_000, 0)},
                        new ItemSpec[]{new ItemSpec(new String[]{"hbm:asphalt"}, 16)},
                        new FluidSpec[0])
        };
    }

    @GameTest(template = "empty")
    public static void portedRecipesKeepExactValues(GameTestHelper helper) {
        for (Case testCase : cases()) {
            ChemicalPlantRecipe recipe = ChemicalPlantRecipes.byId(helper.getLevel(), testCase.id());
            if (recipe == null) { helper.fail("Missing chemical plant recipe " + testCase.id()); return; }
            if (!recipe.name().equals(testCase.name())) {
                helper.fail(testCase.id() + " carries the name " + recipe.name()); return;
            }
            if (recipe.duration() != testCase.duration() || recipe.power() != testCase.power()) {
                helper.fail(testCase.name() + " is " + recipe.duration() + " ticks / " + recipe.power()
                        + " HE/t instead of " + testCase.duration() + " / " + testCase.power()); return;
            }
            if (recipe.pool() != null) { helper.fail(testCase.name() + " was given a blueprint pool"); return; }

            if (recipe.itemInputCount() != testCase.inputs().length) {
                helper.fail(testCase.name() + " has " + recipe.itemInputCount() + " item inputs instead of "
                        + testCase.inputs().length); return;
            }
            for (int i = 0; i < testCase.inputs().length; i++) {
                ItemSpec expected = testCase.inputs()[i];
                ChemicalPlantRecipe.ItemInput input = recipe.itemInput(i);
                if (input.count() != expected.count()) {
                    helper.fail(testCase.name() + " input " + i + " consumes " + input.count() + " instead of "
                            + expected.count()); return;
                }
                if (!checkIngredient(helper, testCase.name() + " input " + i, input.ingredient(), expected.ids())) return;
            }

            if (recipe.fluidInputCount() != testCase.fluidInputs().length) {
                helper.fail(testCase.name() + " has " + recipe.fluidInputCount() + " fluid inputs instead of "
                        + testCase.fluidInputs().length); return;
            }
            for (int i = 0; i < testCase.fluidInputs().length; i++) {
                if (!checkFluid(helper, testCase.name() + " fluid input " + i, recipe.fluidInput(i).fluid(),
                        recipe.fluidInput(i).amount(), recipe.fluidInput(i).pressure(), testCase.fluidInputs()[i])) return;
            }

            if (recipe.itemOutputCount() != testCase.outputs().length) {
                helper.fail(testCase.name() + " has " + recipe.itemOutputCount() + " item outputs instead of "
                        + testCase.outputs().length); return;
            }
            for (int i = 0; i < testCase.outputs().length; i++) {
                ItemSpec expected = testCase.outputs()[i];
                ItemStack stack = recipe.itemOutput(i).stack();
                if (expected.ids().length != 1 || !stack.is(item(expected.ids()[0])) || stack.getCount() != expected.count()) {
                    helper.fail(testCase.name() + " output " + i + " is " + stack + " instead of " + expected.count()
                            + "x " + expected.ids()[0]); return;
                }
                if (recipe.itemOutput(i).chance() != 1F) {
                    helper.fail(testCase.name() + " output " + i + " has chance " + recipe.itemOutput(i).chance()); return;
                }
            }

            if (recipe.fluidOutputCount() != testCase.fluidOutputs().length) {
                helper.fail(testCase.name() + " has " + recipe.fluidOutputCount() + " fluid outputs instead of "
                        + testCase.fluidOutputs().length); return;
            }
            for (int i = 0; i < testCase.fluidOutputs().length; i++) {
                if (!checkFluid(helper, testCase.name() + " fluid output " + i, recipe.fluidOutput(i).fluid(),
                        recipe.fluidOutput(i).amount(), recipe.fluidOutput(i).pressure(), testCase.fluidOutputs()[i])) return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void representativeSkippedRecipesStayAbsent(GameTestHelper helper) {
        if (ChemicalPlantRecipes.SKIPPED_NAMES.contains("chem.asphalt")) {
            helper.fail("chem.asphalt is still on the skip list"); return;
        }
        if (ChemicalPlantRecipes.byName(helper.getLevel(), "chem.asphalt") == null) {
            helper.fail("chem.asphalt is not loaded"); return;
        }
        for (String name : new String[]{TARSAND, CONCRETE}) {
            if (!ChemicalPlantRecipes.SKIPPED_NAMES.contains(name)) {
                helper.fail(name + " is missing from the skip list"); return;
            }
            if (ChemicalPlantRecipes.byName(helper.getLevel(), name) != null) {
                helper.fail("Skipped recipe " + name + " was loaded"); return;
            }
            String path = "hbm:chemical_plant/" + name.replace('.', '_');
            if (ChemicalPlantRecipes.byId(helper.getLevel(), path) != null) {
                helper.fail("Skipped recipe id " + path + " exists in the recipe manager"); return;
            }
        }
        helper.succeed();
    }

    private static boolean checkIngredient(GameTestHelper helper, String label, Ingredient ingredient, String[] ids) {
        Set<String> actual = new TreeSet<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (stack.isEmpty()) { helper.fail(label + " resolves an empty stack"); return false; }
            actual.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        }
        Set<String> expected = new TreeSet<>(Arrays.asList(ids));
        if (!actual.equals(expected)) {
            helper.fail(label + " resolves " + actual + " instead of " + expected); return false;
        }
        for (String id : ids) {
            Item item = item(id);
            if (item == Items.AIR || !ingredient.test(new ItemStack(item))) {
                helper.fail(label + " does not accept " + id); return false;
            }
        }
        return true;
    }

    private static boolean checkFluid(GameTestHelper helper, String label, HbmFluid actual, int amount, int pressure,
                                      FluidSpec expected) {
        HbmFluid fluid = HbmFluids.fromName(expected.fluid());
        if (fluid.isNone() || actual != fluid || amount != expected.amount() || pressure != expected.pressure()) {
            helper.fail(label + " is " + actual.getName() + " " + amount + " mB at pressure " + pressure
                    + " instead of " + expected.fluid() + " " + expected.amount() + " mB at pressure "
                    + expected.pressure()); return false;
        }
        return true;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(id));
    }
}
