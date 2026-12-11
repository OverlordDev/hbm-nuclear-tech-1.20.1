package com.hbm.port.material.circuit;

import com.hbm.port.HbmPort;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the circuit components: registrations, sprites, recipes, skipped recipes and creative entries. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CircuitGameTests {
    private static final String[] PORTED_RECIPES = {
            "circuit_vacuum_tube", "circuit_numitron", "circuit_capacitor_from_aluminium",
            "circuit_capacitor_from_copper", "circuit_pcb"
    };

    private record RecipeDef(String name, CircuitType type, int count, int width, int height) { }

    private static final RecipeDef[] RECIPES = {
            new RecipeDef("circuit_vacuum_tube", CircuitType.VACUUM_TUBE, 1, 1, 3),
            new RecipeDef("circuit_numitron", CircuitType.NUMITRON, 3, 1, 3),
            new RecipeDef("circuit_capacitor_from_aluminium", CircuitType.CAPACITOR, 2, 3, 2),
            new RecipeDef("circuit_capacitor_from_copper", CircuitType.CAPACITOR, 2, 3, 2),
            new RecipeDef("circuit_pcb", CircuitType.PCB, 1, 1, 2)
    };

    @GameTest(template = "empty")
    public static void circuitItemsAndSprites(GameTestHelper helper) {
        CircuitType[] order = CircuitRegistration.creativeOrder();
        if (order.length != 21 || CircuitType.values().length != 21) {
            helper.fail("Expected 21 circuit subtypes");
            return;
        }
        for (CircuitType type : CircuitType.values()) {
            Item item = CircuitRegistration.item(type);
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, type.itemName());
            if (item == null || item == Items.AIR || BuiltInRegistries.ITEM.get(id) != item) {
                helper.fail("Missing item " + type.itemName());
                return;
            }
            ItemStack stack = new ItemStack(item);
            if (stack.getMaxStackSize() != 64) {
                helper.fail("Wrong stack size for " + type.itemName());
                return;
            }
            if (!stack.getDescriptionId().equals("item.hbm." + type.itemName())) {
                helper.fail("Wrong translation key " + stack.getDescriptionId() + " for " + type.itemName());
                return;
            }
            String model = readResource("/assets/hbm/models/item/" + type.itemName() + ".json");
            String texture = CircuitRegistration.texture(type).toString();
            if (model == null || !model.contains(texture)) {
                helper.fail("Missing or wrong model texture for " + type.itemName());
                return;
            }
            if (!texture.endsWith("item/" + type.sprite())) {
                helper.fail("Unexpected texture name " + texture);
                return;
            }
            if (!hasResource("/assets/hbm/textures/item/" + type.sprite() + ".png")) {
                helper.fail("Missing sprite " + type.sprite());
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void circuitRecipes(GameTestHelper helper) {
        for (RecipeDef def : RECIPES) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, def.name())).orElse(null);
            if (recipe == null) {
                helper.fail("Missing recipe " + def.name());
                return;
            }
            Item expected = CircuitRegistration.item(def.type());
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (result.getItem() != expected || result.getCount() != def.count()) {
                helper.fail("Incorrect result for " + def.name());
                return;
            }
            if (!(recipe instanceof ShapedRecipe shaped)
                    || shaped.getWidth() != def.width() || shaped.getHeight() != def.height()) {
                helper.fail("Incorrect pattern size for " + def.name());
                return;
            }
            if (!ingredientsResolve(recipe)) {
                helper.fail("Unresolved ingredient in " + def.name());
                return;
            }
        }
        if (!checkIngredientCount(helper, "circuit_vacuum_tube", new ItemStack(Items.GLASS_PANE), 1)) return;
        if (!checkIngredientCount(helper, "circuit_vacuum_tube", stack("wire_fine_tungsten"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_vacuum_tube", stack("plate_polymer"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_numitron", new ItemStack(Items.GLASS_PANE), 1)) return;
        if (!checkIngredientCount(helper, "circuit_numitron", stack("coil_tungsten"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_numitron", stack("plate_copper"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_aluminium", stack("plate_polymer"), 2)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_aluminium", stack("powder_aluminium"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_aluminium", stack("wire_fine_aluminium"), 2)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_copper", stack("plate_polymer"), 2)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_copper", stack("powder_aluminium"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_copper", stack("wire_fine_copper"), 2)) return;
        if (!checkIngredientCount(helper, "circuit_pcb", stack("plate_polymer"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_pcb", stack("plate_copper"), 1)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeIngredientsResolve(GameTestHelper helper) {
        for (String name : PORTED_RECIPES) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).orElse(null);
            if (recipe == null) {
                helper.fail("Missing recipe " + name);
                return;
            }
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                ItemStack[] matching = ingredient.getItems();
                if (matching.length == 0) {
                    helper.fail("Unresolved ingredient in " + name);
                    return;
                }
                for (ItemStack stack : matching) {
                    if (stack.isEmpty() || stack.getItem() == Items.AIR) {
                        helper.fail("Empty ingredient stack in " + name);
                        return;
                    }
                }
            }
        }
        if (!new ItemStack(Items.GLASS_PANE).is(tag("glass_panes"))) {
            helper.fail("forge:glass_panes does not resolve to vanilla panes");
            return;
        }
        if (!stack("powder_aluminium").is(tag("dusts/aluminum"))
                || !stack("plate_copper").is(tag("plates/copper"))
                || !stack("wire_fine_tungsten").is(tag("wires/fine/tungsten"))
                || !stack("wire_fine_aluminium").is(tag("wires/fine/aluminum"))
                || !stack("wire_fine_copper").is(tag("wires/fine/copper"))) {
            helper.fail("A ported circuit recipe tag does not resolve");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedRecipesAbsent(GameTestHelper helper) {
        for (String name : new String[]{"circuit_controller_chassis"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isPresent()) {
                helper.fail("Skipped recipe was ported: " + name);
                return;
            }
        }
        Map<CircuitType, Integer> circuitResults = new EnumMap<>(CircuitType.class);
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (!(recipe instanceof CraftingRecipe crafting)) continue;
            ItemStack result = crafting.getResultItem(helper.getLevel().registryAccess());
            for (CircuitType type : CircuitType.values()) {
                if (result.is(CircuitRegistration.item(type))) {
                    circuitResults.merge(type, 1, Integer::sum);
                    break;
                }
            }
        }
        if (circuitResults.size() != 5
                || circuitResults.getOrDefault(CircuitType.VACUUM_TUBE, 0) != 1
                || circuitResults.getOrDefault(CircuitType.NUMITRON, 0) != 1
                || circuitResults.getOrDefault(CircuitType.CAPACITOR, 0) != 4
                || circuitResults.getOrDefault(CircuitType.CAPACITOR_TANTALIUM, 0) != 2
                || circuitResults.getOrDefault(CircuitType.PCB, 0) != 2) {
            helper.fail("Unexpected crafting recipes for circuits: " + circuitResults);
            return;
        }
        for (CircuitType type : new CircuitType[]{CircuitType.CONTROLLER_CHASSIS,
                CircuitType.CONTROLLER, CircuitType.QUANTUM, CircuitType.CRYSTAL}) {
            for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                if (recipe instanceof CraftingRecipe crafting
                        && crafting.getResultItem(helper.getLevel().registryAccess()).is(CircuitRegistration.item(type))) {
                    helper.fail("Skipped circuit is craftable: " + type.itemName());
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extendedRecipesAfterMaterials(GameTestHelper helper) {
        if (!checkIngredientCount(helper, "circuit_capacitor_from_niobium_aluminium", stack("nugget_niobium"), 1)
                || !checkIngredientCount(helper, "circuit_capacitor_from_niobium_aluminium", stack("plate_polymer"), 1)
                || !checkIngredientCount(helper, "circuit_capacitor_from_niobium_aluminium", stack("wire_fine_aluminium"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_from_niobium_copper", stack("wire_fine_copper"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_tantalium_from_aluminium", stack("nugget_tantalium"), 1)
                || !checkIngredientCount(helper, "circuit_capacitor_tantalium_from_aluminium", stack("wire_fine_aluminium"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_capacitor_tantalium_from_copper", stack("wire_fine_copper"), 1)) return;
        if (!checkIngredientCount(helper, "circuit_pcb_from_gold_plate", stack("plate_gold"), 1)) return;
        String[][] results = {
                {"circuit_capacitor_from_niobium_aluminium", "circuit_capacitor", "1"},
                {"circuit_capacitor_from_niobium_copper", "circuit_capacitor", "1"},
                {"circuit_capacitor_tantalium_from_aluminium", "circuit_capacitor_tantalium", "1"},
                {"circuit_capacitor_tantalium_from_copper", "circuit_capacitor_tantalium", "1"},
                {"circuit_pcb_from_gold_plate", "circuit_pcb", "4"}};
        for (String[] def : results) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, def[0])).orElse(null);
            if (recipe == null) {
                helper.fail("Missing recipe " + def[0]);
                return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.is(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, def[1])))
                    || result.getCount() != Integer.parseInt(def[2])) {
                helper.fail("Incorrect result for " + def[0]);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeEntries(GameTestHelper helper) {
        List<Item> items = CircuitRegistration.creativeItems();
        if (items.size() != 21) {
            helper.fail("Expected 21 creative entries, got " + items.size());
            return;
        }
        CircuitType[] order = CircuitRegistration.creativeOrder();
        for (int i = 0; i < order.length; i++) {
            if (items.get(i) != CircuitRegistration.item(order[i])) {
                helper.fail("Missing creative entry for " + order[i].itemName());
                return;
            }
        }
        helper.succeed();
    }

    private static boolean ingredientsResolve(Recipe<?> recipe) {
        boolean any = false;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            any = true;
            for (ItemStack stack : ingredient.getItems()) {
                if (stack.isEmpty() || stack.getItem() == Items.AIR) return false;
            }
        }
        return any;
    }

    private static boolean checkIngredientCount(GameTestHelper helper, String name, ItemStack expected, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return false;
        }
        int found = 0;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.test(expected)) found++;
        }
        if (found != count) {
            helper.fail("Recipe " + name + " uses " + expected.getItem() + " " + found + " times, expected " + count);
            return false;
        }
        return true;
    }

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name)));
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }

    private static String readResource(String path) {
        try (InputStream stream = CircuitGameTests.class.getResourceAsStream(path)) {
            if (stream == null) return null;
            StringBuilder builder = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) builder.append(line).append('\n');
            }
            return builder.toString();
        } catch (IOException exception) {
            return null;
        }
    }

    private static boolean hasResource(String path) {
        try (InputStream stream = CircuitGameTests.class.getResourceAsStream(path)) {
            return stream != null;
        } catch (IOException exception) {
            return false;
        }
    }
}
