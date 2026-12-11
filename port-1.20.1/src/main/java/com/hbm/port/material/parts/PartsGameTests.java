package com.hbm.port.material.parts;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the parts chain: registrations, tags, colours, recipes and creative entries. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PartsGameTests {

    @GameTest(template = "empty")
    public static void wireItemsAndTags(GameTestHelper helper) {
        int fine = 0;
        int dense = 0;
        for (WireMaterial material : WireMaterial.values()) {
            if (material.fineTexture() != null) {
                fine++;
                if (!checkWire(helper, "wire_fine_" + material.itemName(), "wires/fine/" + material.tagName(), "wires/fine", material, material.fineTinted())) return;
            }
            if (material.denseTexture() != null) {
                dense++;
                if (!checkWire(helper, "wire_dense_" + material.itemName(), "wires/dense/" + material.tagName(), "wires/dense", material, material.denseTinted())) return;
            }
        }
        if (fine != 6 || dense != 4) {
            helper.fail("Unexpected wire set: " + fine + " fine, " + dense + " dense");
            return;
        }
        for (String name : new String[]{"coil_copper", "coil_copper_torus", "coil_tungsten", "motor"}) {
            Item item = PartsRegistration.item(name);
            if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)) != item) {
                helper.fail("Missing item " + name);
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Wrong stack size for " + name);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wireColours(GameTestHelper helper) {
        if (!checkColour(helper, WireMaterial.COPPER, 0xFDCA88, 0x601E0D, 0xC18336)) return;
        if (!checkColour(helper, WireMaterial.RED_COPPER, 0xFFBA7D, 0xAF1700, 0xE44C0F)) return;
        if (!checkColour(helper, WireMaterial.STEEL, 0xAFAFAF, 0x0F0F0F, 0x4A4A4A)) return;
        if (!checkColour(helper, WireMaterial.LEAD, 0xA6A6B2, 0x03030F, 0x646470)) return;
        if (!checkColour(helper, WireMaterial.ALUMINIUM, 0xFFFFFF, 0x344550, 0xD0B8EB)) return;
        if (!checkColour(helper, WireMaterial.TUNGSTEN, 0x868686, 0x000000, 0x977474)) return;
        if (!checkColour(helper, WireMaterial.TITANIUM, 0xF7F3F2, 0x4F4C4B, 0xA99E79)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coilAndMotorRecipes(GameTestHelper helper) {
        if (!checkResult(helper, "coil_copper_from_iron_ingot", "coil_copper", 1)) return;
        if (!checkResult(helper, "coil_copper_from_steel_ingot", "coil_copper", 1)) return;
        if (!checkResult(helper, "coil_tungsten_from_iron_ingot", "coil_tungsten", 1)) return;
        if (!checkResult(helper, "coil_tungsten_from_steel_ingot", "coil_tungsten", 1)) return;
        if (!checkResult(helper, "coil_copper_torus_from_steel_plate", "coil_copper_torus", 2)) return;
        if (!checkResult(helper, "motor_from_steel_plate", "motor", 2)) return;
        if (!checkIngredient(helper, "coil_copper_from_steel_ingot", stack("wire_fine_red_copper"))) return;
        if (!checkIngredient(helper, "coil_copper_from_steel_ingot", stack("ingot_steel"))) return;
        if (!checkIngredient(helper, "coil_tungsten_from_iron_ingot", stack("wire_fine_tungsten"))) return;
        if (!checkIngredient(helper, "coil_tungsten_from_iron_ingot", new ItemStack(Items.IRON_INGOT))) return;
        if (!checkIngredient(helper, "coil_copper_torus_from_steel_plate", stack("coil_copper"))) return;
        if (!checkIngredient(helper, "coil_copper_torus_from_steel_plate", stack("plate_steel"))) return;
        if (!checkIngredient(helper, "motor_from_steel_plate", stack("wire_fine_red_copper"))) return;
        if (!checkIngredient(helper, "motor_from_steel_plate", stack("coil_copper"))) return;
        if (!checkIngredient(helper, "motor_from_steel_plate", stack("coil_copper_torus"))) return;
        if (!checkIngredient(helper, "motor_from_steel_plate", stack("plate_steel"))) return;
        if (!checkIngredientCount(helper, "coil_copper_from_iron_ingot", stack("wire_fine_red_copper"), 8)) return;
        if (!checkIngredientCount(helper, "coil_copper_from_iron_ingot", new ItemStack(Items.IRON_INGOT), 1)) return;
        if (!checkIngredientCount(helper, "coil_copper_from_steel_ingot", stack("wire_fine_red_copper"), 8)) return;
        if (!checkIngredientCount(helper, "coil_copper_from_steel_ingot", stack("ingot_steel"), 1)) return;
        if (!checkIngredientCount(helper, "coil_tungsten_from_iron_ingot", stack("wire_fine_tungsten"), 8)) return;
        if (!checkIngredientCount(helper, "coil_tungsten_from_iron_ingot", new ItemStack(Items.IRON_INGOT), 1)) return;
        if (!checkIngredientCount(helper, "coil_tungsten_from_steel_ingot", stack("wire_fine_tungsten"), 8)) return;
        if (!checkIngredientCount(helper, "coil_tungsten_from_steel_ingot", stack("ingot_steel"), 1)) return;
        if (!checkIngredientCount(helper, "coil_copper_torus_from_steel_plate", stack("coil_copper"), 4)) return;
        if (!checkIngredientCount(helper, "coil_copper_torus_from_steel_plate", stack("plate_steel"), 1)) return;
        if (!checkIngredientCount(helper, "motor_from_steel_plate", stack("wire_fine_red_copper"), 1)) return;
        if (!checkIngredientCount(helper, "motor_from_steel_plate", stack("plate_steel"), 2)) return;
        if (!checkIngredientCount(helper, "motor_from_steel_plate", stack("coil_copper"), 1)) return;
        if (!checkIngredientCount(helper, "motor_from_steel_plate", stack("coil_copper_torus"), 1)) return;
        for (String metal : new String[]{"copper", "red_copper", "aluminium", "tungsten"}) {
            if (!checkResult(helper, "ingot_" + metal + "_from_wire_fine", "ingot_" + metal, 1)) return;
            if (!checkIngredientCount(helper, "ingot_" + metal + "_from_wire_fine", stack("wire_fine_" + metal), 9)) return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeIngredientsResolve(GameTestHelper helper) {
        String[] recipes = {"coil_copper_from_iron_ingot", "coil_copper_from_steel_ingot",
                "coil_tungsten_from_iron_ingot", "coil_tungsten_from_steel_ingot",
                "coil_copper_torus_from_steel_plate", "motor_from_steel_plate",
                "ingot_copper_from_wire_fine", "ingot_red_copper_from_wire_fine",
                "ingot_aluminium_from_wire_fine", "ingot_tungsten_from_wire_fine"};
        for (String name : recipes) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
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
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeEntries(GameTestHelper helper) {
        List<Item> items = PartsRegistration.creativeItems();
        if (items.size() != 14) {
            helper.fail("Expected 14 creative entries, got " + items.size());
            return;
        }
        for (WireMaterial material : WireMaterial.values()) {
            if (material.fineTexture() != null && !items.contains(PartsRegistration.item("wire_fine_" + material.itemName()))) {
                helper.fail("Missing creative entry for fine " + material.itemName());
                return;
            }
            if (material.denseTexture() != null && !items.contains(PartsRegistration.item("wire_dense_" + material.itemName()))) {
                helper.fail("Missing creative entry for dense " + material.itemName());
                return;
            }
        }
        for (String name : new String[]{"coil_copper", "coil_copper_torus", "coil_tungsten", "motor"}) {
            if (!items.contains(PartsRegistration.item(name))) {
                helper.fail("Missing creative entry for " + name);
                return;
            }
        }
        helper.succeed();
    }

    private static boolean checkWire(GameTestHelper helper, String name, String materialTag, String shapeTag, WireMaterial material, boolean tinted) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name));
        if (item == Items.AIR || item != PartsRegistration.item(name)) {
            helper.fail("Missing item " + name);
            return false;
        }
        ItemStack stack = new ItemStack(item);
        if (!stack.is(tag(materialTag)) || !stack.is(tag(shapeTag))) {
            helper.fail("Missing wire tags for " + name);
            return false;
        }
        int expected = tinted ? material.moltenColor() : 0xFFFFFF;
        if (PartsRegistration.tint(stack, 0) != expected) {
            helper.fail("Wrong tint for " + name);
            return false;
        }
        return true;
    }

    private static boolean checkColour(GameTestHelper helper, WireMaterial material, int light, int dark, int molten) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark || material.moltenColor() != molten) {
            helper.fail("Colours changed for " + material.itemName());
            return false;
        }
        return true;
    }

    private static boolean checkResult(GameTestHelper helper, String name, String item, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return false;
        }
        Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", item));
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (expected == Items.AIR || result.getItem() != expected || result.getCount() != count) {
            helper.fail("Incorrect result for " + name);
            return false;
        }
        return true;
    }

    private static boolean checkIngredient(GameTestHelper helper, String name, ItemStack expected) {
        return checkIngredientCount(helper, name, expected, -1);
    }

    private static boolean checkIngredientCount(GameTestHelper helper, String name, ItemStack expected, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return false;
        }
        int found = 0;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.test(expected)) found++;
        }
        if (found == 0) {
            helper.fail("Recipe " + name + " does not accept " + expected.getItem());
            return false;
        }
        if (count >= 0 && found != count) {
            helper.fail("Recipe " + name + " uses " + expected.getItem() + " " + found + " times, expected " + count);
            return false;
        }
        return true;
    }

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)));
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
