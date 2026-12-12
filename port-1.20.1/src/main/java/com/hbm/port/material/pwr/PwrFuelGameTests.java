package com.hbm.port.material.pwr;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the PWR fuel family: the forty-five registered items, the complete original fuel
 * table, the twelve expressible RodRecipes entries, the three documented skipped recipes and the
 * fresh/hot/depleted ordinal mapping used by the reactor and the fuel pool.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PwrFuelGameTests {

    private record Expected(String id, double heat, double yield, boolean logarithmic, double level,
                            double div, String label, float radiation) { }

    /** Every row of {@code EnumPWRFuel}, in ordinal order, with the exact label and hazard. */
    private static final List<Expected> EXPECTED = List.of(
            new Expected("MEU", 5.0D, 1_000_000_000D, true, 600, 2_500,
                    "log10(x / 2,500.0 + 1.0) * 600.0", 0.5F),
            new Expected("HEU233", 7.5D, 1_000_000_000D, false, 25, 1,
                    "sqrt(x) * 25.000", 5.0F),
            new Expected("HEU235", 7.5D, 1_000_000_000D, false, 22.5, 1,
                    "sqrt(x) * 22.500", 1.0F),
            new Expected("MEN", 7.5D, 1_000_000_000D, true, 675, 2_500,
                    "log10(x / 2,500.0 + 1.0) * 675.0", 1.5F),
            new Expected("HEN237", 7.5D, 1_000_000_000D, false, 27.5, 1,
                    "sqrt(x) * 27.500", 2.5F),
            new Expected("MOX", 7.5D, 1_000_000_000D, true, 600, 2_500,
                    "log10(x / 2,500.0 + 1.0) * 600.0", 2.5F),
            new Expected("MEP", 7.5D, 1_000_000_000D, true, 675, 2_500,
                    "log10(x / 2,500.0 + 1.0) * 675.0", 6.25F),
            new Expected("HEP239", 10.0D, 1_000_000_000D, false, 22.5, 1,
                    "sqrt(x) * 22.500", 5.0F),
            new Expected("HEP241", 10.0D, 1_000_000_000D, false, 25, 1,
                    "sqrt(x) * 25.000", 25.0F),
            new Expected("MEA", 7.5D, 1_000_000_000D, true, 750, 2_500,
                    "log10(x / 2,500.0 + 1.0) * 750.0", 9.0F),
            new Expected("HEA242", 10.0D, 1_000_000_000D, false, 25, 1,
                    "sqrt(x) * 25.000", 9.5F),
            new Expected("HES326", 12.5D, 1_000_000_000D, false, 27.5, 1,
                    "sqrt(x) * 27.500", 15.0F),
            new Expected("HES327", 12.5D, 1_000_000_000D, false, 30, 1,
                    "sqrt(x) * 30.000", 17.5F),
            new Expected("BFB_AM_MIX", 2.5D, 250_000_000D, false, 15, 1,
                    "sqrt(x) * 15.000", 4.5F),
            new Expected("BFB_PU241", 2.5D, 250_000_000D, false, 15, 1,
                    "sqrt(x) * 15.000", 12.5F));

    private record RecipeCase(String name, String result, String[] pattern, Map<Character, String> keys) { }

    /** The twelve RodRecipes PWR entries whose billets and plate_polymer exist in this port. */
    private static List<RecipeCase> recipeCases() {
        List<RecipeCase> cases = new ArrayList<>();
        cases.add(new RecipeCase("pwr_fuel_meu_from_billets", "pwr_fuel_meu",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_uranium_fuel", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_heu233_from_billets", "pwr_fuel_heu233",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_u233", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_heu235_from_billets", "pwr_fuel_heu235",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_u235", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_hen237_from_billets", "pwr_fuel_hen237",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_neptunium", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_mox_from_billets", "pwr_fuel_mox",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_mox_fuel", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_mep_from_billets", "pwr_fuel_mep",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_pu_mix", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_hep239_from_billets", "pwr_fuel_hep239",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_pu239", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_hep241_from_billets", "pwr_fuel_hep241",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_pu241", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_mea_from_billets", "pwr_fuel_mea",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_am_mix", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_hea242_from_billets", "pwr_fuel_hea242",
                new String[]{"F", "I", "F"}, Map.of('F', "billet_am242", 'I', "plate_polymer")));
        cases.add(new RecipeCase("pwr_fuel_bfb_am_mix_from_billets", "pwr_fuel_bfb_am_mix",
                new String[]{"NFN", "NIN", "NBN"}, Map.of('N', "nugget_plutonium_fuel",
                        'F', "billet_am_mix", 'I', "plate_polymer", 'B', "billet_bismuth")));
        cases.add(new RecipeCase("pwr_fuel_bfb_pu241_from_billets", "pwr_fuel_bfb_pu241",
                new String[]{"NFN", "NIN", "NBN"}, Map.of('N', "nugget_uranium_fuel",
                        'F', "billet_pu241", 'I', "plate_polymer", 'B', "billet_bismuth")));
        return cases;
    }

    @GameTest(template = "empty")
    public static void pwrFuelItemsKeepOriginalStackSizesAndContainers(GameTestHelper helper) {
        int expectedCount = PwrFuels.ALL.size();
        if (expectedCount != 15 || PwrFuelRegistration.FRESH.size() != 15
                || PwrFuelRegistration.HOT.size() != 15 || PwrFuelRegistration.DEPLETED.size() != 15) {
            helper.fail("Expected fifteen fresh, hot and depleted PWR fuel items");
            return;
        }
        for (PwrFuel fuel : PwrFuels.ALL) {
            if (!checkItem(helper, PwrFuelRegistration.fresh(fuel), fuel.item())) return;
            if (!checkItem(helper, PwrFuelRegistration.hot(fuel), fuel.hotItem())) return;
            if (!checkItem(helper, PwrFuelRegistration.depleted(fuel), fuel.depletedItem())) return;
            if (!(PwrFuelRegistration.fresh(fuel) instanceof PwrFuelItem item) || item.fuel() != fuel) {
                helper.fail("Fresh rod " + fuel.item() + " does not use its fuel table row");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelTableMatchesTheOriginalEnum(GameTestHelper helper) {
        if (PwrFuels.ALL.size() != 15 || PwrFuels.BY_ID.size() != 15 || PwrFuels.BY_ITEM.size() != 15
                || PwrFuels.BY_HOT_ITEM.size() != 15 || PwrFuels.BY_DEPLETED_ITEM.size() != 15) {
            helper.fail("The PWR fuel table must contain all fifteen EnumPWRFuel rows");
            return;
        }
        for (int i = 0; i < EXPECTED.size(); i++) {
            Expected expected = EXPECTED.get(i);
            PwrFuel fuel = PwrFuels.ALL.get(i);
            if (!fuel.id().equals(expected.id()) || PwrFuels.byIndex(i) != fuel
                    || PwrFuels.get(expected.id()) != fuel) {
                helper.fail("PWR fuel row " + i + " is " + fuel.id() + " instead of " + expected.id());
                return;
            }
            if (fuel.heatEmission() != expected.heat() || fuel.yield() != expected.yield()) {
                helper.fail(fuel.id() + " has the wrong heat or yield");
                return;
            }
            Function function = fuel.function();
            boolean logarithmic = function instanceof Function.FunctionLogarithmic;
            if (logarithmic != expected.logarithmic()) {
                helper.fail(fuel.id() + " uses the wrong reactivity function type");
                return;
            }
            if (!(function instanceof Function.FunctionSingleArg single)
                    || single.level() != expected.level()
                    || function.div() != expected.div()
                    || function.off() != (expected.logarithmic() ? 1D : 0D)) {
                helper.fail(fuel.id() + " has wrong function parameters");
                return;
            }
            if (!function.getLabelForFuel().equals(expected.label())) {
                helper.fail(fuel.id() + " label is " + function.getLabelForFuel()
                        + " instead of " + expected.label());
                return;
            }
            String danger = expected.logarithmic()
                    ? ChatFormatting.YELLOW + "MEDIUM / LOGARITHMIC"
                    : ChatFormatting.YELLOW + "MEDIUM / SQUARE ROOT";
            if (!function.getDangerFromFuel().equals(danger)) {
                helper.fail(fuel.id() + " has the wrong fuel type label");
                return;
            }
            double x = 2_500D;
            double expectedOutput = expected.logarithmic()
                    ? Math.log10(x / expected.div() + 1D) * expected.level()
                    : (Math.sqrt(x + 1D / ((x + 2D) * (x + 2D))) - 1D / (x + 2D)) * expected.level();
            if (Math.abs(function.effonix(x) - expectedOutput) > 1.0E-9D) {
                helper.fail(fuel.id() + " reactivity is " + function.effonix(x)
                        + " instead of " + expectedOutput);
                return;
            }
            if (fuel.baseRadiation() != expected.radiation()
                    || fuel.hotRadiation() != expected.radiation() * 10F
                    || fuel.depletedRadiation() != expected.radiation() * 10F
                    || fuel.hotHazard() != 5F) {
                helper.fail(fuel.id() + " has the wrong radiation or hot hazard values");
                return;
            }
            if (HazardRegistry.getPwrFuelRadiation(fuel.id().toLowerCase(java.util.Locale.US))
                    != expected.radiation()) {
                helper.fail("HazardRegistry disagrees with the table for " + fuel.id());
                return;
            }
        }
        if (PwrFuels.byIndex(-1) != null || PwrFuels.byIndex(15) != null) {
            helper.fail("Out-of-range enum ordinals must not resolve to a fuel row");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pwrFuelRecipesMatchTheOriginalPatterns(GameTestHelper helper) {
        int freshRecipes = 0;
        for (RecipeCase testCase : recipeCases()) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(testCase.name())).orElse(null);
            if (!(recipe instanceof CraftingRecipe crafting) || recipe.getType() != RecipeType.CRAFTING) {
                helper.fail("Missing shaped PWR fuel recipe " + testCase.name());
                return;
            }
            Item expected = BuiltInRegistries.ITEM.get(id(testCase.result()));
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (expected == Items.AIR || !result.is(expected) || result.getCount() != 1) {
                helper.fail("Recipe " + testCase.name() + " returned " + result);
                return;
            }
            TransientCraftingContainer grid = grid(testCase);
            if (!crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe " + testCase.name() + " does not match its original pattern");
                return;
            }
            if (!crafting.assemble(grid, helper.getLevel().registryAccess()).is(expected)) {
                helper.fail("Recipe " + testCase.name() + " assembled the wrong item");
                return;
            }
            var selected = helper.getLevel().getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
            if (selected.isEmpty() || !selected.get().getResultItem(helper.getLevel().registryAccess()).is(expected)) {
                helper.fail("The recipe manager does not select " + testCase.name());
                return;
            }
        }
        Set<Item> freshItems = new HashSet<>();
        for (PwrFuel fuel : PwrFuels.ALL) freshItems.add(PwrFuelRegistration.fresh(fuel));
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() == RecipeType.CRAFTING
                    && freshItems.contains(recipe.getResultItem(helper.getLevel().registryAccess()).getItem())) {
                freshRecipes++;
            }
        }
        if (freshRecipes != 12) {
            helper.fail("Expected twelve PWR fuel crafting recipes, found " + freshRecipes);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedPwrFuelRecipesStayAbsent(GameTestHelper helper) {
        for (String skipped : new String[]{"pwr_fuel_men", "pwr_fuel_hes326", "pwr_fuel_hes327"}) {
            Item item = BuiltInRegistries.ITEM.get(id(skipped));
            if (item == Items.AIR) {
                helper.fail("Skipped PWR fuel item is not registered: " + skipped);
                return;
            }
            for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                if (recipe.getResultItem(helper.getLevel().registryAccess()).is(item)) {
                    helper.fail("Unexpected recipe for skipped PWR fuel " + skipped + ": " + recipe.getId());
                    return;
                }
            }
        }
        // The reactor slice now registers the structural PWR blocks, so the original
        // "stay out until the assembly ingredients exist" guard is no longer applicable.
        if (BuiltInRegistries.BLOCK.get(id("pwr_fuel")) == Blocks.AIR) {
            helper.fail("The PWR fuel block is missing although the reactor slice is present");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotAndDepletedMappingsFollowTheOriginalOrder(GameTestHelper helper) {
        Set<String> allNames = new HashSet<>();
        for (int i = 0; i < PwrFuels.ALL.size(); i++) {
            PwrFuel fuel = PwrFuels.byIndex(i);
            if (fuel == null || !allNames.add(fuel.item()) || !allNames.add(fuel.hotItem())
                    || !allNames.add(fuel.depletedItem())) {
                helper.fail("The fresh/hot/depleted names at ordinal " + i + " are missing or duplicated");
                return;
            }
            if (!PwrFuels.BY_HOT_ITEM.get(fuel.hotItem()).equals(fuel)
                    || !PwrFuels.BY_DEPLETED_ITEM.get(fuel.depletedItem()).equals(fuel)
                    || !PwrFuels.BY_ITEM.get(fuel.item()).equals(fuel)) {
                helper.fail("The item maps do not resolve " + fuel.id() + " back to its row");
                return;
            }
            if (PwrFuelRegistration.hot(fuel) == PwrFuelRegistration.fresh(fuel)
                    || PwrFuelRegistration.depleted(fuel) == PwrFuelRegistration.fresh(fuel)
                    || PwrFuelRegistration.depleted(fuel) == PwrFuelRegistration.hot(fuel)) {
                helper.fail("The hot and depleted items of " + fuel.id() + " must be distinct");
                return;
            }
            if (!BuiltInRegistries.ITEM.getKey(PwrFuelRegistration.hot(fuel))
                    .equals(id(fuel.hotItem()))
                    || !BuiltInRegistries.ITEM.getKey(PwrFuelRegistration.depleted(fuel))
                    .equals(id(fuel.depletedItem()))) {
                helper.fail("Wrong registry id for the hot or depleted item of " + fuel.id());
                return;
            }
        }
        helper.succeed();
    }

    private static boolean checkItem(GameTestHelper helper, Item item, String name) {
        if (item == null || item == Items.AIR) {
            helper.fail("Missing PWR fuel item " + name);
            return false;
        }
        if (!BuiltInRegistries.ITEM.getKey(item).equals(id(name))) {
            helper.fail("PWR fuel item " + name + " is registered as " + BuiltInRegistries.ITEM.getKey(item));
            return false;
        }
        if (item.getMaxStackSize() != 64 || item.hasCraftingRemainingItem()) {
            helper.fail("PWR fuel item " + name + " must stack to 64 and have no container");
            return false;
        }
        return true;
    }

    private static TransientCraftingContainer grid(RecipeCase testCase) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < testCase.pattern().length; row++) {
            for (int column = 0; column < testCase.pattern()[row].length(); column++) {
                char key = testCase.pattern()[row].charAt(column);
                if (key != ' ') {
                    grid.setItem(row * 3 + column, new ItemStack(BuiltInRegistries.ITEM.get(id(testCase.keys().get(key)))));
                }
            }
        }
        return grid;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
