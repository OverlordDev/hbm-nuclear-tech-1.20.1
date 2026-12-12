package com.hbm.port.material.zirnox;

import com.hbm.port.HbmPort;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

/**
 * Game tests for the ZIRNOX rod family: item registration, the original fuel table, the eight
 * rod-filling recipes that can be ported, the documented skipped recipes and the creative tab.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ZirnoxRodGameTests {
    private static final String[][] FILLING_RECIPES = {
            {"rod_zirnox_natural_uranium_fuel", "billet_uranium"},
            {"rod_zirnox_uranium_fuel", "billet_uranium_fuel"},
            {"rod_zirnox_th232", "billet_th232"},
            {"rod_zirnox_thorium_fuel", "billet_thorium_fuel"},
            {"rod_zirnox_mox_fuel", "billet_mox_fuel"},
            {"rod_zirnox_plutonium_fuel", "billet_plutonium_fuel"},
            {"rod_zirnox_u233_fuel", "billet_u233"},
            {"rod_zirnox_u235_fuel", "billet_u235"}};

    @GameTest(template = "empty")
    public static void rodItemsKeepOriginalStackSizesAndContainers(GameTestHelper helper) {
        Item empty = ZirnoxRodRegistration.ROD_ZIRNOX_EMPTY.get();
        if (!isRegistered(empty, ZirnoxFuels.EMPTY_ROD) || empty.getMaxStackSize() != 64) {
            helper.fail("rod_zirnox_empty is missing or does not stack to 64");
            return;
        }
        if (empty.hasCraftingRemainingItem()) {
            helper.fail("rod_zirnox_empty must not have a container item");
            return;
        }
        Item tritium = ZirnoxRodRegistration.ROD_ZIRNOX_TRITIUM.get();
        if (!isRegistered(tritium, ZirnoxFuels.TRITIUM_ROD) || tritium.getMaxStackSize() != 1
                || !containerIs(tritium, empty)) {
            helper.fail("rod_zirnox_tritium does not have stack size 1 and the empty rod container");
            return;
        }
        if (ZirnoxRodRegistration.FUEL_RODS.size() != 11) {
            helper.fail("Expected eleven full ZIRNOX rods, got " + ZirnoxRodRegistration.FUEL_RODS.size());
            return;
        }
        for (ZirnoxFuel fuel : ZirnoxFuels.ALL) {
            RegistryObject<Item> object = ZirnoxRodRegistration.FUEL_RODS.get(fuel.item());
            Item rod = object == null ? null : object.get();
            if (!isRegistered(rod, fuel.item())) {
                helper.fail("Missing ZIRNOX fuel rod " + fuel.item());
                return;
            }
            if (rod.getMaxStackSize() != 1) {
                helper.fail("Fuel rod " + fuel.item() + " does not stack to 1");
                return;
            }
            if (rod.hasCraftingRemainingItem()) {
                helper.fail("Fuel rod " + fuel.item() + " must not have a container item");
                return;
            }
            if (!(rod instanceof ZirnoxRodItem zirnoxRod) || zirnoxRod.fuel() != fuel) {
                helper.fail("Fuel rod " + fuel.item() + " does not use its fuel table row");
                return;
            }
            ItemStack stack = new ItemStack(rod);
            if (zirnoxRod.isBarVisible(stack)) {
                helper.fail("A fresh fuel rod " + fuel.item() + " must not show a depletion bar");
                return;
            }
            ZirnoxRodItem.setLifeTime(stack, fuel.maxLife() / 2);
            if (!zirnoxRod.isBarVisible(stack) || zirnoxRod.getBarWidth(stack) != 6) {
                helper.fail("Fuel rod " + fuel.item() + " does not track its life in NBT");
                return;
            }
            ZirnoxRodItem.incrementLifeTime(stack);
            if (ZirnoxRodItem.getLifeTime(stack) != fuel.maxLife() / 2 + 1) {
                helper.fail("Fuel rod " + fuel.item() + " does not increment its life");
                return;
            }
        }
        if (ZirnoxRodRegistration.DEPLETED_RODS.size() != 9) {
            helper.fail("Expected nine depleted ZIRNOX rods, got " + ZirnoxRodRegistration.DEPLETED_RODS.size());
            return;
        }
        for (Map.Entry<String, RegistryObject<Item>> entry : ZirnoxRodRegistration.DEPLETED_RODS.entrySet()) {
            Item rod = entry.getValue().get();
            if (!isRegistered(rod, entry.getKey()) || rod.getMaxStackSize() != 64 || !containerIs(rod, empty)) {
                helper.fail("Depleted rod " + entry.getKey() + " does not keep its stack size or container");
                return;
            }
            String texture = entry.getKey().equals("rod_zirnox_natural_uranium_fuel_depleted")
                    ? "rod_zirnox_uranium_fuel_depleted" : entry.getKey();
            if (!texture.equals(ZirnoxFuels.DEPLETED_TEXTURES.get(entry.getKey()))) {
                helper.fail("Depleted rod " + entry.getKey() + " has the wrong original texture mapping");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelTableMatchesTheOriginalEnum(GameTestHelper helper) {
        if (ZirnoxFuels.ALL.size() != 11 || ZirnoxFuels.BY_ID.size() != 11 || ZirnoxFuels.BY_ITEM.size() != 11) {
            helper.fail("The ZIRNOX fuel table must contain all eleven EnumZirnoxType rows");
            return;
        }
        if (!checkFuel(helper, "NATURAL_URANIUM_FUEL", 250_000, 30, false,
                "rod_zirnox_natural_uranium_fuel", "rod_zirnox_natural_uranium_fuel_depleted", null)) return;
        if (!checkFuel(helper, "URANIUM_FUEL", 200_000, 50, false,
                "rod_zirnox_uranium_fuel", "rod_zirnox_uranium_fuel_depleted", null)) return;
        if (!checkFuel(helper, "TH232", 20_000, 0, true,
                "rod_zirnox_th232", "rod_zirnox_thorium_fuel", "THORIUM_FUEL")) return;
        if (!checkFuel(helper, "THORIUM_FUEL", 200_000, 40, false,
                "rod_zirnox_thorium_fuel", "rod_zirnox_thorium_fuel_depleted", null)) return;
        if (!checkFuel(helper, "MOX_FUEL", 165_000, 75, false,
                "rod_zirnox_mox_fuel", "rod_zirnox_mox_fuel_depleted", null)) return;
        if (!checkFuel(helper, "PLUTONIUM_FUEL", 175_000, 65, false,
                "rod_zirnox_plutonium_fuel", "rod_zirnox_plutonium_fuel_depleted", null)) return;
        if (!checkFuel(helper, "U233_FUEL", 150_000, 100, false,
                "rod_zirnox_u233_fuel", "rod_zirnox_u233_fuel_depleted", null)) return;
        if (!checkFuel(helper, "U235_FUEL", 165_000, 85, false,
                "rod_zirnox_u235_fuel", "rod_zirnox_u235_fuel_depleted", null)) return;
        if (!checkFuel(helper, "LES_FUEL", 150_000, 150, false,
                "rod_zirnox_les_fuel", "rod_zirnox_les_fuel_depleted", null)) return;
        if (!checkFuel(helper, "LITHIUM", 20_000, 0, true,
                "rod_zirnox_lithium", "rod_zirnox_tritium", null)) return;
        if (!checkFuel(helper, "ZFB_MOX", 50_000, 35, false,
                "rod_zirnox_zfb_mox", "rod_zirnox_zfb_mox_depleted", null)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rodFillingRecipesMatchTheOriginalCounts(GameTestHelper helper) {
        Item empty = ZirnoxRodRegistration.ROD_ZIRNOX_EMPTY.get();
        for (String[] test : FILLING_RECIPES) {
            String recipeName = test[0] + "_from_billets";
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(recipeName)).orElse(null);
            if (recipe == null) {
                helper.fail("Missing ZIRNOX rod recipe " + recipeName);
                return;
            }
            Item rod = ZirnoxRodRegistration.item(test[0]);
            Item billet = BuiltInRegistries.ITEM.get(id(test[1]));
            if (rod == null || billet == Items.AIR) {
                helper.fail("Recipe " + recipeName + " refers to an unregistered item");
                return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.is(rod) || result.getCount() != 1) {
                helper.fail("Recipe " + recipeName + " has the wrong result");
                return;
            }
            int emptyCount = 0;
            int billetCount = 0;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.test(new ItemStack(empty))) emptyCount++;
                if (ingredient.test(new ItemStack(billet))) billetCount++;
            }
            if (recipe.getIngredients().size() != 3 || emptyCount != 1 || billetCount != 2) {
                helper.fail("Recipe " + recipeName + " must use one empty rod and two billets");
                return;
            }
        }
        Recipe<?> emptyRecipe = helper.getLevel().getRecipeManager().byKey(id("rod_zirnox_empty")).orElse(null);
        if (emptyRecipe == null || emptyRecipe.getResultItem(helper.getLevel().registryAccess()).getCount() != 4) {
            helper.fail("rod_zirnox_empty recipe is missing or does not yield 4");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedRodRecipesStayAbsent(GameTestHelper helper) {
        Set<Item> depleted = new HashSet<>();
        for (RegistryObject<Item> object : ZirnoxRodRegistration.DEPLETED_RODS.values()) depleted.add(object.get());
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.isEmpty() && (result.is(ZirnoxRodRegistration.item("rod_zirnox_les_fuel"))
                    || result.is(ZirnoxRodRegistration.item("rod_zirnox_lithium")))) {
                helper.fail("A documented skipped ZIRNOX recipe is loaded: " + recipe.getId());
                return;
            }
            for (Ingredient ingredient : recipe.getIngredients()) {
                for (Item rod : depleted) {
                    if (ingredient.test(new ItemStack(rod))) {
                        // The waste slice supplies the original depleted-rod recycling: 1 rod -> 2 hot waste.
                        String path = BuiltInRegistries.ITEM.getKey(result.getItem()).getPath();
                        if (recipe.getIngredients().size() != 1 || !path.startsWith("waste_")
                                || !path.endsWith("_hot") || result.getCount() != 2) {
                            helper.fail("Depleted rod is used outside the two-hot-waste recycling: " + recipe.getId());
                            return;
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeTabContainsEveryRod(GameTestHelper helper) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.TOOLS_AND_UTILITIES);
        if (tab == null) {
            helper.fail("The tools and utilities creative tab is missing");
            return;
        }
        MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility> entries = new MutableHashedLinkedMap<>();
        BuildCreativeModeTabContentsEvent event = new BuildCreativeModeTabContentsEvent(tab,
                CreativeModeTabs.TOOLS_AND_UTILITIES,
                new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS, false,
                        helper.getLevel().registryAccess()), entries);
        ZirnoxRodRegistration.addCreativeItems(event);
        Set<Item> accepted = new HashSet<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry : event.getEntries()) {
            accepted.add(entry.getKey().getItem());
        }
        for (RegistryObject<Item> object : ZirnoxRodRegistration.rodItems().values()) {
            if (!accepted.contains(object.get())) {
                helper.fail("Creative tab is missing " + object.getId());
                return;
            }
        }
        helper.succeed();
    }

    private static boolean checkFuel(GameTestHelper helper, String id, int maxLife, int heat, boolean breeding,
            String item, String output, String outputSubtype) {
        ZirnoxFuel fuel = ZirnoxFuels.get(id);
        if (fuel == null) {
            helper.fail("Missing fuel table row " + id);
            return false;
        }
        if (!fuel.item().equals(item) || fuel.maxLife() != maxLife || fuel.burnTime() != maxLife
                || fuel.heat() != heat || fuel.totalHeat() != (long) maxLife * heat
                || fuel.breeding() != breeding || !fuel.texture().equals(item)) {
            helper.fail("Fuel table row " + id + " does not match EnumZirnoxType");
            return false;
        }
        if (!fuel.outputItem().equals(output) || !fuel.depletionTarget().equals(output)
                || (fuel.breedingOutput() != null && !fuel.breedingOutput().equals(output))
                || (breeding != (fuel.breedingOutput() != null))) {
            helper.fail("Fuel table row " + id + " has the wrong depletion or breeding target");
            return false;
        }
        if (outputSubtype == null ? fuel.outputSubtype() != null || fuel.breedsIntoRod()
                : !outputSubtype.equals(fuel.outputSubtype()) || !fuel.breedsIntoRod()) {
            helper.fail("Fuel table row " + id + " has the wrong breeding output subtype");
            return false;
        }
        return true;
    }

    private static boolean isRegistered(Item item, String name) {
        return item != null && item != Items.AIR && BuiltInRegistries.ITEM.get(id(name)) == item;
    }

    private static boolean containerIs(Item item, Item container) {
        return item.hasCraftingRemainingItem() && item.getCraftingRemainingItem() == container;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
