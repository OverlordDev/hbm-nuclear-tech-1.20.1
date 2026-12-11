package com.hbm.port.recipe;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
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
 * Game tests for the crafting-table recipes of the machines, blocks and parts that this slice ports
 * from {@code CraftingManager}: the wood burner, the red cable, the universal fluid duct and the
 * sawblade.
 *
 * <p>The table below is the authoritative copy of the original 1.7.10 recipes; {@code merge/recipes/NOTES.md}
 * repeats it with the skipped variants. Each case is matched in a real 3x3 {@link TransientCraftingContainer}
 * and assembled, so a recipe that loads but cannot be crafted (an unresolved tag, a wrong key) fails here.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipePortGameTests {

    private record Case(String recipe, String[] pattern, Map<Character, ItemStack> keys, String result, int count) { }

    /** Every recipe this slice adds, with the exact original pattern, keys, result and count. */
    private static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        cases.add(new Case("machine_wood_burner_from_steel_plate", new String[]{"PPP", "CFC", "I I"},
                Map.of('P', stack("plate_steel"), 'C', stack("coil_copper"), 'F', new ItemStack(Items.FURNACE), 'I', new ItemStack(Items.IRON_INGOT)),
                "machine_wood_burner", 1));
        cases.add(new Case("red_cable_from_polymer_plate", new String[]{" W ", "RRR", " W "},
                Map.of('W', stack("plate_polymer"), 'R', stack("wire_fine_red_copper")),
                "red_cable", 16));
        cases.add(new Case("fluid_duct_from_steel_plate", new String[]{"SAS", "   ", "SAS"},
                Map.of('S', stack("plate_steel"), 'A', stack("plate_aluminium")),
                "fluid_duct", 8));
        cases.add(new Case("fluid_duct_from_steel_plate_colored", new String[]{"ASA", "   ", "ASA"},
                Map.of('S', stack("plate_steel"), 'A', stack("plate_aluminium")),
                "fluid_duct", 8));
        cases.add(new Case("sawblade_from_steel_plate", new String[]{"III", "ICI", "III"},
                Map.of('I', stack("plate_steel"), 'C', new ItemStack(Items.IRON_INGOT)),
                "sawblade", 1));
        return cases;
    }

    @GameTest(template = "empty")
    public static void recipeFilesLoadWithResolvableIngredients(GameTestHelper helper) {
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
            Item expected = BuiltInRegistries.ITEM.get(id(testCase.result()));
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (expected == Items.AIR || result.getItem() != expected || result.getCount() != testCase.count()) {
                helper.fail("Recipe " + testCase.recipe() + " returned " + result + " instead of "
                        + testCase.count() + "x " + testCase.result());
                return;
            }
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                ItemStack[] matching = ingredient.getItems();
                if (matching.length == 0) {
                    helper.fail("Unresolved ingredient in " + testCase.recipe());
                    return;
                }
                for (ItemStack stack : matching) {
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
    public static void recipesCraftInThreeByThreeGrid(GameTestHelper helper) {
        for (Case testCase : cases()) {
            TransientCraftingContainer grid = grid(testCase);
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(testCase.recipe())).orElse(null);
            if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe " + testCase.recipe() + " does not match its original pattern");
                return;
            }
            ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
            Item expected = BuiltInRegistries.ITEM.get(id(testCase.result()));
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
    public static void skippedMachineRecipesStayAbsent(GameTestHelper helper) {
        for (String skipped : new String[]{"machine_condenser", "machine_electric_furnace"}) {
            Item item = BuiltInRegistries.ITEM.get(id(skipped));
            if (item == Items.AIR) {
                helper.fail("Skipped result is not even registered: " + skipped);
                return;
            }
            for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                if (recipe.getType() == RecipeType.CRAFTING
                        && recipe.getResultItem(helper.getLevel().registryAccess()).is(item)) {
                    helper.fail("Unexpected crafting recipe for skipped machine " + skipped + ": " + recipe.getId());
                    return;
                }
            }
        }
        int ducts = 0;
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() == RecipeType.CRAFTING
                    && recipe.getResultItem(helper.getLevel().registryAccess()).is(BuiltInRegistries.ITEM.get(id("fluid_duct")))) {
                ducts++;
            }
        }
        if (ducts != 3) {
            helper.fail("Expected the three expressible fluid duct variants, found " + ducts);
            return;
        }
        helper.succeed();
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

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id(name)));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
