package com.hbm.port.material.waste;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the nuclear waste slice: the 73 item values, the two original WasteClass tables,
 * every ported 1-9 / billet / rod conversion, the hazard values, and the recipes that stay absent
 * because their machines or blocks are not part of this port.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class WasteGameTests {
    private static final String[][] LONG_TABLE = {
            {"URANIUM235", "Uranium-235", "0", "0"},
            {"URANIUM233", "Uranium-233", "0", "50"},
            {"NEPTUNIUM", "Neptunium-237", "0", "100"},
            {"THORIUM", "Thorium-232", "0", "0"},
            {"SCHRABIDIUM", "Schrabidium-326", "0", "250"}};
    private static final String[][] SHORT_TABLE = {
            {"URANIUM235", "Uranium-235", "0", "100"},
            {"URANIUM233", "Uranium-233", "50", "100"},
            {"NEPTUNIUM", "Neptunium-237", "150", "500"},
            {"PLUTONIUM239", "Plutonium-239", "250", "1000"},
            {"PLUTONIUM240", "Plutonium-240", "350", "1000"},
            {"PLUTONIUM241", "Plutonium-241", "500", "1000"},
            {"AMERICIUM242", "Americium-242", "750", "1000"},
            {"SCHRABIDIUM", "Schrabidium-326", "1000", "1000"}};

    /** RodRecipes.java lines 39-47: depleted rod to two hot wastes, in the original order. */
    private static final String[][] ROD_RECYCLING = {
            {"waste_natural_uranium", "rod_zirnox_natural_uranium_fuel_depleted"},
            {"waste_uranium", "rod_zirnox_uranium_fuel_depleted"},
            {"waste_thorium", "rod_zirnox_thorium_fuel_depleted"},
            {"waste_mox", "rod_zirnox_mox_fuel_depleted"},
            {"waste_plutonium", "rod_zirnox_plutonium_fuel_depleted"},
            {"waste_u233", "rod_zirnox_u233_fuel_depleted"},
            {"waste_u235", "rod_zirnox_u235_fuel_depleted"},
            {"waste_schrabidium", "rod_zirnox_les_fuel_depleted"},
            {"waste_zfb_mox", "rod_zirnox_zfb_mox_depleted"}};

    @GameTest(template = "empty")
    public static void itemsKeepOriginalStackSizesAndSubtypes(GameTestHelper helper) {
        if (WasteRegistration.itemIds().size() != 73 || WasteRegistration.allItems().size() != 73) {
            helper.fail("Expected 73 waste items, got " + WasteRegistration.itemIds().size());
            return;
        }
        for (String id : WasteRegistration.itemIds()) {
            Item item = WasteRegistration.item(id);
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (item == Items.AIR || !key.getNamespace().equals(HbmPort.MOD_ID) || !key.getPath().equals(id)) {
                helper.fail("Waste item " + id + " is not registered under its own id");
                return;
            }
            if (item.getMaxStackSize() != 64 || item.hasCraftingRemainingItem()) {
                helper.fail("Waste item " + id + " must stack to 64 and have no container");
                return;
            }
        }
        if (WasteRegistration.LONG.size() != 5 || WasteRegistration.LONG_TINY.size() != 5
                || WasteRegistration.LONG_DEPLETED.size() != 5 || WasteRegistration.LONG_DEPLETED_TINY.size() != 5
                || WasteRegistration.SHORT.size() != 8 || WasteRegistration.SHORT_TINY.size() != 8
                || WasteRegistration.SHORT_DEPLETED.size() != 8 || WasteRegistration.SHORT_DEPLETED_TINY.size() != 8) {
            helper.fail("Wrong number of waste class items");
            return;
        }
        for (WasteLongClass type : WasteLongClass.values()) {
            if (!(WasteRegistration.longWaste(type) instanceof WasteLongItem longItem) || longItem.wasteClass() != type) {
                helper.fail("Long waste " + type.id() + " lost its WasteClass");
                return;
            }
            if (!(WasteRegistration.longWasteTiny(type) instanceof WasteLongItem)
                    || !(WasteRegistration.longWasteDepleted(type) instanceof WasteLongItem)
                    || !(WasteRegistration.longWasteDepletedTiny(type) instanceof WasteLongItem)) {
                helper.fail("Long waste variants of " + type.id() + " do not use the long waste item");
                return;
            }
        }
        for (WasteShortClass type : WasteShortClass.values()) {
            if (!(WasteRegistration.shortWaste(type) instanceof WasteShortItem shortItem) || shortItem.wasteClass() != type) {
                helper.fail("Short waste " + type.id() + " lost its WasteClass");
                return;
            }
            if (!(WasteRegistration.shortWasteTiny(type) instanceof WasteShortItem)
                    || !(WasteRegistration.shortWasteDepleted(type) instanceof WasteShortItem)
                    || !(WasteRegistration.shortWasteDepletedTiny(type) instanceof WasteShortItem)) {
                helper.fail("Short waste variants of " + type.id() + " do not use the short waste item");
                return;
            }
        }
        if (!(WasteRegistration.item(WasteRegistration.NUCLEAR_WASTE) instanceof NuclearWasteItem)
                || !(WasteRegistration.item(WasteRegistration.NUCLEAR_WASTE_TINY) instanceof NuclearWasteItem)) {
            helper.fail("nuclear_waste and nuclear_waste_tiny must use the ItemNuclearWaste port");
            return;
        }
        for (String base : WasteRegistration.DEPLETED_FUEL) {
            if (!(WasteRegistration.depletedFuel(base) instanceof DepletedFuelItem cold) || cold.hot()) {
                helper.fail("Depleted fuel " + base + " must be the cold ItemDepletedFuel value");
                return;
            }
            if (!(WasteRegistration.depletedFuelHot(base) instanceof DepletedFuelItem hot) || !hot.hot()) {
                helper.fail("Depleted fuel " + base + "_hot must be the hot ItemDepletedFuel value");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wasteClassTablesKeepOriginalValues(GameTestHelper helper) {
        WasteLongClass[] longs = WasteLongClass.values();
        WasteShortClass[] shorts = WasteShortClass.values();
        if (longs.length != LONG_TABLE.length || shorts.length != SHORT_TABLE.length) {
            helper.fail("WasteClass enum sizes do not match the original");
            return;
        }
        for (int i = 0; i < longs.length; i++) {
            WasteLongClass type = longs[i];
            String[] row = LONG_TABLE[i];
            if (!type.name().equals(row[0]) || !type.name.equals(row[1])
                    || type.liquid != Integer.parseInt(row[2]) || type.gas != Integer.parseInt(row[3])
                    || !type.id().equals(row[0].toLowerCase(java.util.Locale.ROOT))
                    || WasteLongClass.byMetadata(i) != type) {
                helper.fail("ItemWasteLong.WasteClass mismatch at " + row[0]);
                return;
            }
        }
        for (int i = 0; i < shorts.length; i++) {
            WasteShortClass type = shorts[i];
            String[] row = SHORT_TABLE[i];
            if (!type.name().equals(row[0]) || !type.name.equals(row[1])
                    || type.liquid != Integer.parseInt(row[2]) || type.gas != Integer.parseInt(row[3])
                    || !type.id().equals(row[0].toLowerCase(java.util.Locale.ROOT))
                    || WasteShortClass.byMetadata(i) != type) {
                helper.fail("ItemWasteShort.WasteClass mismatch at " + row[0]);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void conversionRecipesAreExact(GameTestHelper helper) {
        for (WasteLongClass type : WasteLongClass.values()) {
            if (!checkOneToNine(helper, "nuclear_waste_long_" + type.id(), "nuclear_waste_long_tiny_" + type.id())) return;
            if (!checkOneToNine(helper, "nuclear_waste_long_depleted_" + type.id(),
                    "nuclear_waste_long_depleted_tiny_" + type.id())) return;
        }
        for (WasteShortClass type : WasteShortClass.values()) {
            if (!checkOneToNine(helper, "nuclear_waste_short_" + type.id(), "nuclear_waste_short_tiny_" + type.id())) return;
            if (!checkOneToNine(helper, "nuclear_waste_short_depleted_" + type.id(),
                    "nuclear_waste_short_depleted_tiny_" + type.id())) return;
        }
        if (!checkOneToNine(helper, "nuclear_waste", "nuclear_waste_tiny")) return;
        if (!expectShaped(helper, "billet_nuclear_waste_from_tinies", new String[]{"###", "###"},
                "nuclear_waste_tiny", "billet_nuclear_waste", 1)) return;
        if (!expectShapeless(helper, "nuclear_waste_tiny_from_billet", new String[]{"billet_nuclear_waste"},
                "nuclear_waste_tiny", 6)) return;
        if (!expectShaped(helper, "billet_nuclear_waste_from_waste", new String[]{"##"},
                "nuclear_waste", "billet_nuclear_waste", 3)) return;
        if (!expectShapeless(helper, "nuclear_waste_from_billets",
                new String[]{"billet_nuclear_waste", "billet_nuclear_waste", "billet_nuclear_waste"},
                "nuclear_waste", 2)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zirnoxDepletedRodsRecycleIntoTwoHotWastes(GameTestHelper helper) {
        for (String[] pair : ROD_RECYCLING) {
            String waste = pair[0];
            String rod = pair[1];
            String recipeId = waste + "_hot_from_" + rod;
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(recipeId)).orElse(null);
            if (!(recipe instanceof CraftingRecipe crafting)) {
                helper.fail("Missing depleted rod recycling recipe " + recipeId);
                return;
            }
            if (recipe.getIngredients().size() != 1 || !recipe.getIngredients().get(0).test(new ItemStack(item(rod)))) {
                helper.fail("Recipe " + recipeId + " must take exactly one " + rod);
                return;
            }
            TransientCraftingContainer grid = grid(new String[]{"#"}, new ItemStack(item(rod)));
            if (!crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe " + recipeId + " does not match its depleted rod");
                return;
            }
            ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
            if (!result.is(item(waste + "_hot")) || result.getCount() != 2) {
                helper.fail("Recipe " + recipeId + " returned " + result + " instead of 2x " + waste + "_hot");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedWasteRecipesStayAbsent(GameTestHelper helper) {
        for (String block : new String[]{"block_waste", "block_waste_painted", "block_waste_vitrified"}) {
            if (BuiltInRegistries.ITEM.get(id(block)) == Items.AIR) {
                helper.fail("Missing waste block item: " + block);
                return;
            }
        }
        // nuclear_waste_vitrified is registered by the oreproc2 slice (the PUREX
        // vitrification rows output it); the tiny variant stays unported.
        if (BuiltInRegistries.ITEM.get(id("nuclear_waste_vitrified")) == Items.AIR) {
            helper.fail("Missing vitrified waste item: nuclear_waste_vitrified");
            return;
        }
        if (BuiltInRegistries.ITEM.get(id("nuclear_waste_vitrified_tiny")) != Items.AIR) {
            helper.fail("Out-of-scope vitrified item is registered: nuclear_waste_vitrified_tiny");
            return;
        }
        int wasteRecipes = 0;
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() != RecipeType.CRAFTING) continue;
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            String path = BuiltInRegistries.ITEM.getKey(result.getItem()).getPath();
            if (WasteRegistration.allItems().containsKey(path)) wasteRecipes++;
        }
        // 72 = the 69 waste-recipe rows pinned before breedrod1 plus the three original
        // RodRecipes WASTE-rod -> billet_nuclear_waste unload recipes added by that slice.
        if (wasteRecipes != 72) {
            helper.fail("Expected 72 crafting recipes including both waste block conversions and "
                    + "the three WASTE-rod unloads, found " + wasteRecipes);
            return;
        }
        for (String cold : WasteRegistration.DEPLETED_FUEL) {
            Item coldItem = WasteRegistration.depletedFuel(cold);
            for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                if (recipe.getType() == RecipeType.CRAFTING
                        && recipe.getResultItem(helper.getLevel().registryAccess()).is(coldItem)) {
                    helper.fail("Cold waste " + cold + " must not have a crafting source: " + recipe.getId());
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tooltipsKeepWasteClassAndCoolingHint(GameTestHelper helper) {
        List<Component> tooltip = new ArrayList<>();
        Item longWaste = WasteRegistration.longWaste(WasteLongClass.URANIUM235);
        longWaste.appendHoverText(new ItemStack(longWaste), null, tooltip, TooltipFlag.NORMAL);
        if (tooltip.isEmpty() || !tooltip.get(0).equals(Component.literal("Uranium-235").withStyle(ChatFormatting.ITALIC))) {
            helper.fail("Long waste tooltip lost its italic WasteClass name");
            return;
        }
        tooltip.clear();
        Item hot = WasteRegistration.depletedFuelHot("waste_uranium");
        hot.appendHoverText(new ItemStack(hot), null, tooltip, TooltipFlag.NORMAL);
        if (tooltip.isEmpty() || !tooltip.get(0).equals(
                Component.translatable("desc.item.wasteCooling").withStyle(ChatFormatting.GOLD))) {
            helper.fail("Hot depleted fuel lost its cooling hint");
            return;
        }
        tooltip.clear();
        Item cold = WasteRegistration.depletedFuel("waste_uranium");
        cold.appendHoverText(new ItemStack(cold), null, tooltip, TooltipFlag.NORMAL);
        if (!tooltip.isEmpty()) {
            helper.fail("Cold depleted fuel must not show the cooling hint");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wasteRadiationMatchesHazardRegistry(GameTestHelper helper) {
        Object[][] values = {
                {"nuclear_waste", 15.0F, 0.0F},
                {"nuclear_waste_tiny", 1.5F, 0.0F},
                {"billet_nuclear_waste", 7.5F, 0.0F},
                {"nuclear_waste_long_uranium235", 5.0F, 0.0F},
                {"nuclear_waste_long_tiny_schrabidium", 0.5F, 0.0F},
                {"nuclear_waste_long_depleted_thorium", 0.5F, 0.0F},
                {"nuclear_waste_long_depleted_tiny_thorium", 0.05F, 0.0F},
                {"nuclear_waste_short_neptunium", 30.0F, 5.0F},
                {"nuclear_waste_short_tiny_schrabidium", 3.0F, 5.0F},
                {"nuclear_waste_short_depleted_plutonium241", 3.0F, 0.0F},
                {"nuclear_waste_short_depleted_tiny_americium242", 0.3F, 0.0F},
                {"waste_natural_uranium", 6.46875F, 0.0F},
                {"waste_natural_uranium_hot", 86.25F, 5.0F},
                {"waste_uranium", 5.625F, 0.0F},
                {"waste_uranium_hot", 75.0F, 5.0F},
                {"waste_thorium_hot", 56.25F, 5.0F},
                {"waste_mox_hot", 75.0F, 5.0F},
                {"waste_plutonium_hot", 93.75F, 5.0F},
                {"waste_u233_hot", 75.0F, 5.0F},
                {"waste_u235_hot", 82.5F, 5.0F},
                {"waste_schrabidium_hot", 112.5F, 5.0F},
                {"waste_zfb_mox_hot", 37.5F, 5.0F}};
        for (Object[] row : values) {
            String id = (String) row[0];
            Item item = WasteRegistration.item(id);
            if (item == null) {
                helper.fail("Missing waste item " + id);
                return;
            }
            float radiation = HazardRegistry.getRadiation(new ItemStack(item));
            float expectedRadiation = (Float) row[1];
            if (Math.abs(radiation - expectedRadiation) > 1.0E-5F) {
                helper.fail("Radiation of " + id + " is " + radiation + " instead of " + expectedRadiation);
                return;
            }
            float heat = HazardRegistry.getWasteHeat(BuiltInRegistries.ITEM.getKey(item).getPath());
            if (Math.abs(heat - (Float) row[2]) > 1.0E-5F) {
                helper.fail("HOT hazard of " + id + " is " + heat + " instead of " + row[2]);
                return;
            }
        }
        if (DepletedFuelItem.HOT_TINT != 0xFFBFA5) {
            helper.fail("Hot depleted fuel tint must stay the original 0xFFBFA5");
            return;
        }
        helper.succeed();
    }

    private static boolean checkOneToNine(GameTestHelper helper, String big, String tiny) {
        if (!expectShaped(helper, big + "_from_tiny", new String[]{"###", "###", "###"}, tiny, big, 1)) return false;
        return expectShaped(helper, tiny + "_from_big", new String[]{"#"}, big, tiny, 9);
    }

    private static boolean expectShaped(GameTestHelper helper, String recipeId, String[] pattern,
            String ingredient, String output, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(recipeId)).orElse(null);
        if (!(recipe instanceof CraftingRecipe crafting)) {
            helper.fail("Missing shaped recipe " + recipeId);
            return false;
        }
        TransientCraftingContainer grid = grid(pattern, new ItemStack(item(ingredient)));
        if (!crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + recipeId + " does not match its original pattern");
            return false;
        }
        long used = crafting.getIngredients().stream().filter(input -> !input.isEmpty()).count();
        if (used != countCells(pattern)) {
            helper.fail("Recipe " + recipeId + " has " + used + " ingredients instead of " + countCells(pattern));
            return false;
        }
        for (Ingredient input : crafting.getIngredients()) {
            if (!input.isEmpty() && !input.test(new ItemStack(item(ingredient)))) {
                helper.fail("Recipe " + recipeId + " accepts the wrong ingredient");
                return false;
            }
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(item(output)) || result.getCount() != count) {
            helper.fail("Recipe " + recipeId + " assembled " + result + " instead of " + count + "x " + output);
            return false;
        }
        return true;
    }

    private static boolean expectShapeless(GameTestHelper helper, String recipeId, String[] ingredients,
            String output, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(recipeId)).orElse(null);
        if (!(recipe instanceof CraftingRecipe crafting)) {
            helper.fail("Missing shapeless recipe " + recipeId);
            return false;
        }
        if (recipe.getIngredients().size() != ingredients.length) {
            helper.fail("Recipe " + recipeId + " has the wrong ingredient count");
            return false;
        }
        for (String ingredient : ingredients) {
            if (recipe.getIngredients().stream().noneMatch(input -> input.test(new ItemStack(item(ingredient))))) {
                helper.fail("Recipe " + recipeId + " does not accept " + ingredient);
                return false;
            }
        }
        TransientCraftingContainer grid = grid(ingredients);
        if (!crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + recipeId + " does not match its ingredients");
            return false;
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(item(output)) || result.getCount() != count) {
            helper.fail("Recipe " + recipeId + " assembled " + result + " instead of " + count + "x " + output);
            return false;
        }
        return true;
    }

    private static int countCells(String[] pattern) {
        int cells = 0;
        for (String row : pattern) for (int i = 0; i < row.length(); i++) if (row.charAt(i) != ' ') cells++;
        return cells;
    }

    private static TransientCraftingContainer grid(String[] ingredients) {
        AbstractContainerMenu menu = menu();
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < ingredients.length; i++) {
            grid.setItem(i, new ItemStack(item(ingredients[i])));
        }
        return grid;
    }

    private static TransientCraftingContainer grid(String[] pattern, ItemStack ingredient) {
        AbstractContainerMenu menu = menu();
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int column = 0; column < pattern[row].length(); column++) {
                if (pattern[row].charAt(column) != ' ') grid.setItem(row * 3 + column, ingredient.copy());
            }
        }
        return grid;
    }

    private static AbstractContainerMenu menu() {
        return new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
    }

    private static Item item(String id) {
        Item item = WasteRegistration.item(id);
        return item == null ? BuiltInRegistries.ITEM.get(id(id)) : item;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
