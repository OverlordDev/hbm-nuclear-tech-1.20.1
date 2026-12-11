package com.hbm.port.recipe;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Second recipe audit: every recipe that the newer ingredients unblocked. The table below is the
 * authoritative copy of the original {@code CraftingManager}, {@code AnvilRecipes} and
 * {@code AssemblyMachineRecipes} entries; {@code merge/recipes2/NOTES.md} repeats it with the
 * skipped variants and their missing ids.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeAudit2GameTests {

    private record Case(String recipe, String[] pattern, Map<Character, ItemStack> keys, String result, int count) { }

    private record AssemblyCase(String recipe, int duration, long power, String pool, String group,
                                String[] inputs, int[] counts, String output) { }

    private static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        cases.add(new Case("canister_empty", new String[]{"S ", "AA", "AA"},
                Map.of('S', stack("plate_steel"), 'A', stack("plate_aluminium")), "canister_empty", 2));
        cases.add(new Case("gas_empty", new String[]{"S ", "AA", "AA"},
                Map.of('S', stack("plate_copper"), 'A', stack("plate_steel")), "gas_empty", 2));
        cases.add(new Case("fluid_duct_from_iron_plate", new String[]{"IAI", "   ", "IAI"},
                Map.of('I', stack("plate_iron"), 'A', stack("plate_aluminium")), "fluid_duct", 8));
        cases.add(new Case("solar_mirror", new String[]{"AAA", " B ", "SSS"},
                Map.of('A', stack("plate_aluminium"), 'B', stack("steel_beam"), 'S', stack("ingot_steel")),
                "solar_mirror", 3));
        cases.add(new Case("upgrade_template", new String[]{"WIW", "PCP", "WIW"},
                Map.of('W', stack("wire_fine_copper"), 'I', stack("plate_iron"),
                        'P', stack("plate_polymer"), 'C', stack("circuit_analog")),
                "upgrade_template", 1));
        cases.add(new Case("fluid_identifier", new String[]{"D", "C", "P"},
                Map.of('D', new ItemStack(Items.RED_DYE), 'C', stack("circuit_vacuum_tube"), 'P', stack("plate_iron")),
                "fluid_identifier", 1));
        cases.add(new Case("fluid_tank_empty", new String[]{"121", "1G1", "121"},
                Map.of('1', stack("plate_aluminium"), '2', stack("plate_iron"), 'G', new ItemStack(Items.GLASS_PANE)),
                "fluid_tank_empty", 8));
        cases.add(new Case("fluid_tank_lead_empty", new String[]{"LUL", "LTL", "LUL"},
                Map.of('L', stack("plate_lead"), 'U', stack("billet_u238"), 'T', stack("fluid_tank_empty")),
                "fluid_tank_lead_empty", 4));
        cases.add(new Case("fluid_barrel_empty", new String[]{"121", "1G1", "121"},
                Map.of('1', stack("plate_steel"), '2', stack("plate_aluminium"), 'G', new ItemStack(Items.GLASS_PANE)),
                "fluid_barrel_empty", 2));
        return cases;
    }

    private static List<AssemblyCase> assemblyCases() {
        return List.of(
                // AssemblyMachineRecipes 68: ass.plategold, 60 ticks, 100 HE, pooled with the other plates.
                new AssemblyCase("plate_gold", 60, 100L, AssemblyRecipes.POOL_PLATES, AssemblyRecipes.GROUP_PLATES,
                        new String[]{"minecraft:gold_ingot"}, new int[]{1}, "plate_gold"),
                // AssemblyMachineRecipes 87-88: ass.platebismuth, 200 ticks, 100 HE, not pooled.
                new AssemblyCase("plate_bismuth", 200, 100L, null, null,
                        new String[]{"nugget_bismuth", "billet_u238", "powder_niobium"}, new int[]{2, 2, 1},
                        "plate_bismuth"));
    }

    @GameTest(template = "empty")
    public static void portedCraftingRecipesMatchTheOriginal(GameTestHelper helper) {
        for (Case testCase : cases()) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(testCase.recipe())).orElse(null);
            if (recipe == null) {
                helper.fail("Missing recipe " + testCase.recipe());
                return;
            }
            if (recipe.getType() != RecipeType.CRAFTING || !(recipe instanceof CraftingRecipe)) {
                helper.fail("Recipe " + testCase.recipe() + " is not a crafting recipe");
                return;
            }
            Item expected = item(testCase.result());
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (expected == Items.AIR || result.getItem() != expected || result.getCount() != testCase.count()) {
                helper.fail("Recipe " + testCase.recipe() + " returned " + result + " instead of "
                        + testCase.count() + "x " + testCase.result());
                return;
            }
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                if (ingredient.getItems().length == 0) {
                    helper.fail("Unresolved ingredient in " + testCase.recipe());
                    return;
                }
                for (ItemStack stack : ingredient.getItems()) {
                    if (stack.isEmpty() || stack.getItem() == Items.AIR) {
                        helper.fail("Empty ingredient stack in " + testCase.recipe());
                        return;
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portedCraftingRecipesCraftInThreeByThreeGrid(GameTestHelper helper) {
        for (Case testCase : cases()) {
            TransientCraftingContainer grid = grid(testCase);
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(testCase.recipe())).orElse(null);
            if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe " + testCase.recipe() + " does not match its original pattern");
                return;
            }
            ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
            Item expected = item(testCase.result());
            if (result.getItem() != expected || result.getCount() != testCase.count()) {
                helper.fail("Recipe " + testCase.recipe() + " assembled " + result + " instead of "
                        + testCase.count() + "x " + testCase.result());
                return;
            }
            var selected = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
            if (selected.isEmpty() || selected.get().getResultItem(helper.getLevel().registryAccess()).getItem() != expected) {
                helper.fail("Recipe manager does not craft " + testCase.result() + " from the original pattern");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portedAssemblyRecipesMatchTheOriginal(GameTestHelper helper) {
        for (AssemblyCase testCase : assemblyCases()) {
            AssemblyRecipe recipe = (AssemblyRecipe) helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, "assembly/" + testCase.recipe()))
                    .filter(candidate -> candidate instanceof AssemblyRecipe)
                    .orElse(null);
            if (recipe == null) {
                helper.fail("Missing assembly recipe " + testCase.recipe());
                return;
            }
            if (recipe.duration() != testCase.duration() || recipe.power() != testCase.power()
                    || !Objects.equals(recipe.pool(), testCase.pool())
                    || !Objects.equals(recipe.group(), testCase.group())) {
                helper.fail("Assembly recipe " + testCase.recipe() + " does not carry the original duration/power/pool/group");
                return;
            }
            if (recipe.inputCount() != testCase.inputs().length) {
                helper.fail("Assembly recipe " + testCase.recipe() + " has the wrong input count");
                return;
            }
            Item output = item(testCase.output());
            if (output == Items.AIR || !recipe.output().is(output) || recipe.output().getCount() != 1) {
                helper.fail("Assembly recipe " + testCase.recipe() + " does not output one " + testCase.output());
                return;
            }
            SimpleContainer container = new SimpleContainer(12);
            for (int i = 0; i < testCase.inputs().length; i++) {
                Item input = item(testCase.inputs()[i]);
                ItemStack stack = new ItemStack(input, testCase.counts()[i]);
                if (recipe.count(i) != testCase.counts()[i] || !recipe.input(i).test(stack)) {
                    helper.fail("Assembly recipe " + testCase.recipe() + " input " + i + " does not match "
                            + testCase.inputs()[i] + " x" + testCase.counts()[i]);
                    return;
                }
                container.setItem(i, stack);
            }
            if (!recipe.matchesInputs(container)) {
                helper.fail("Assembly recipe " + testCase.recipe() + " did not match its exact input grid");
                return;
            }
            container.setItem(0, new ItemStack(Items.DIRT));
            if (recipe.matchesInputs(container)) {
                helper.fail("Assembly recipe " + testCase.recipe() + " matched dirt in the first slot");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portedAnvilRecipeMatchesTheOriginal(GameTestHelper helper) {
        AnvilConstructionRecipe recipe = null;
        Item plate = item("plate_bismuth");
        for (AnvilConstructionRecipe candidate : AnvilRecipes.getConstruction()) {
            if (candidate.output.size() == 1 && candidate.output.get(0).stack.is(plate)
                    && candidate.output.get(0).stack.getCount() == 1) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null) {
            helper.fail("Missing the bismuth plate construction recipe");
            return;
        }
        AnvilOutput output = recipe.output.get(0);
        if (recipe.tierLower != 4 || recipe.tierUpper != -1 || recipe.getOverlay() != OverlayType.CONSTRUCTION
                || output.chance != 1.0F) {
            helper.fail("The bismuth plate recipe does not carry the original tier/overlay/chance");
            return;
        }
        if (recipe.input.size() != 3) {
            helper.fail("The bismuth plate recipe has " + recipe.input.size() + " ingredients instead of three");
            return;
        }
        if (!match(recipe, "nugget_bismuth", 2) || !match(recipe, "billet_u238", 2)
                || !match(recipe, "powder_niobium", 1)) {
            helper.fail("The bismuth plate recipe ingredients do not match the original");
            return;
        }
        helper.succeed();
    }

    private static boolean match(AnvilConstructionRecipe recipe, String id, int count) {
        ItemStack stack = stack(id);
        for (AnvilIngredient input : recipe.input) {
            if (input.stacksize == count && input.matches(stack)) return true;
        }
        return false;
    }

    private static TransientCraftingContainer grid(Case testCase) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < testCase.pattern().length; row++) {
            for (int column = 0; column < testCase.pattern()[row].length(); column++) {
                char key = testCase.pattern()[row].charAt(column);
                if (key != ' ') grid.setItem(row * 3 + column, testCase.keys().get(key).copy());
            }
        }
        return grid;
    }

    private static Item item(String name) {
        String path = name.contains(":") ? name : HbmPort.MOD_ID + ":" + name;
        return BuiltInRegistries.ITEM.get(new ResourceLocation(path));
    }

    private static ItemStack stack(String name) {
        return new ItemStack(item(name));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
