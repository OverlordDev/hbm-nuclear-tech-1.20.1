package com.hbm.port.material.parts2;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import java.util.ArrayList;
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

/** Game tests for the parts2 slice: registrations, tags, tints, recipes, absent content and creative tabs. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Parts2GameTests {
    private static final String[] COMPONENTS = {
            "coil_gold", "coil_gold_torus", "crt_display", "centrifuge_element", "turbine_titanium"};
    private static final String[] RECIPES = {
            "bolt_tungsten_from_ingots", "bolt_lead_from_ingots", "bolt_steel_from_ingots",
            "plate_cast_iron_from_steel_bolts",
            "coil_gold_from_iron_ingot", "coil_gold_from_steel_ingot",
            "coil_gold_torus_from_iron_plate", "coil_gold_torus_from_steel_plate",
            "gold_ingot_from_wire_fine", "crt_display"};

    @GameTest(template = "empty")
    public static void itemsAndTags(GameTestHelper helper) {
        for (BoltMaterial material : BoltMaterial.values()) {
            if (!checkItem(helper, material.id())) return;
            ItemStack stack = new ItemStack(Parts2Registration.item(material.id()));
            if (!stack.is(tag("bolts/" + material.tagName())) || !stack.is(tag("bolts"))) {
                helper.fail("Missing bolt tags for " + material.id());
                return;
            }
        }
        for (CastPlateMaterial material : CastPlateMaterial.values()) {
            if (!checkItem(helper, material.id())) return;
            ItemStack stack = new ItemStack(Parts2Registration.item(material.id()));
            if (!stack.is(tag("plates/cast_" + material.tagName())) || !stack.is(tag("plates/cast"))) {
                helper.fail("Missing cast plate tags for " + material.id());
                return;
            }
        }
        for (ShellMaterial material : ShellMaterial.values()) {
            if (!checkItem(helper, material.id())) return;
            ItemStack stack = new ItemStack(Parts2Registration.item(material.id()));
            if (!stack.is(tag("shells/" + material.tagName())) || !stack.is(tag("shells"))) {
                helper.fail("Missing shell tags for " + material.id());
                return;
            }
        }
        if (!checkItem(helper, "wire_fine_gold") || !checkItem(helper, "wire_dense_gold")) return;
        if (!new ItemStack(Parts2Registration.item("wire_fine_gold")).is(tag("wires/fine/gold"))
                || !new ItemStack(Parts2Registration.item("wire_fine_gold")).is(tag("wires/fine"))) {
            helper.fail("Missing fine gold wire tags");
            return;
        }
        if (!new ItemStack(Parts2Registration.item("wire_dense_gold")).is(tag("wires/dense/gold"))
                || !new ItemStack(Parts2Registration.item("wire_dense_gold")).is(tag("wires/dense"))) {
            helper.fail("Missing dense gold wire tags");
            return;
        }
        for (String name : COMPONENTS) {
            if (!checkItem(helper, name)) return;
        }
        if (Parts2Registration.creativeItems().size() != itemNames().size()) {
            helper.fail("Unexpected item count");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void palettesAndTints(GameTestHelper helper) {
        if (!checkPalette(helper, BoltMaterial.TUNGSTEN, 0x868686, 0x000000, 0x977474)) return;
        if (!checkPalette(helper, BoltMaterial.LEAD, 0xA6A6B2, 0x03030F, 0x646470)) return;
        if (!checkPalette(helper, BoltMaterial.STEEL, 0xAFAFAF, 0x0F0F0F, 0x4A4A4A)) return;
        if (!checkPalette(helper, CastPlateMaterial.IRON, 0xFFFFFF, 0x353535, 0xFFA259)) return;
        if (!checkPalette(helper, CastPlateMaterial.GOLD, 0xFFFF8B, 0xC26E00, 0xE8D754)) return;
        if (!checkPalette(helper, CastPlateMaterial.TITANIUM, 0xF7F3F2, 0x4F4C4B, 0xA99E79)) return;
        if (!checkPalette(helper, CastPlateMaterial.COPPER, 0xFDCA88, 0x601E0D, 0xC18336)) return;
        if (!checkPalette(helper, CastPlateMaterial.TUNGSTEN, 0x868686, 0x000000, 0x977474)) return;
        if (!checkPalette(helper, CastPlateMaterial.ALUMINIUM, 0xFFFFFF, 0x344550, 0xD0B8EB)) return;
        if (!checkPalette(helper, CastPlateMaterial.LEAD, 0xA6A6B2, 0x03030F, 0x646470)) return;
        if (!checkPalette(helper, CastPlateMaterial.STEEL, 0xAFAFAF, 0x0F0F0F, 0x4A4A4A)) return;
        if (!checkPalette(helper, ShellMaterial.TITANIUM, 0xF7F3F2, 0x4F4C4B, 0xA99E79)) return;
        if (!checkPalette(helper, ShellMaterial.COPPER, 0xFDCA88, 0x601E0D, 0xC18336)) return;
        if (!checkPalette(helper, ShellMaterial.ALUMINIUM, 0xFFFFFF, 0x344550, 0xD0B8EB)) return;
        if (!checkPalette(helper, ShellMaterial.STEEL, 0xAFAFAF, 0x0F0F0F, 0x4A4A4A)) return;
        for (BoltMaterial material : BoltMaterial.values()) {
            if (!checkTint(helper, material.id(), material.moltenColor())) return;
        }
        for (CastPlateMaterial material : CastPlateMaterial.values()) {
            if (!checkTint(helper, material.id(), material.moltenColor())) return;
        }
        for (ShellMaterial material : ShellMaterial.values()) {
            if (!checkTint(helper, material.id(), material.moltenColor())) return;
        }
        if (!checkTint(helper, "wire_dense_gold", 0xE8D754)) return;
        if (!checkTint(helper, "wire_fine_gold", 0xFFFFFF)) return;
        for (String name : COMPONENTS) {
            if (!checkTint(helper, name, 0xFFFFFF)) return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipes(GameTestHelper helper) {
        for (String[] bolt : new String[][]{
                {"bolt_tungsten", "tungsten"}, {"bolt_lead", "lead"}, {"bolt_steel", "steel"}}) {
            String recipe = bolt[0] + "_from_ingots";
            if (!checkResult(helper, recipe, "hbm:" + bolt[0], 16)) return;
            if (!checkIngredientCount(helper, recipe, stack("ingot_" + bolt[1]), 2)) return;
        }
        if (!checkResult(helper, "plate_cast_iron_from_steel_bolts", "hbm:plate_cast_iron", 1)) return;
        if (!checkIngredientCount(helper, "plate_cast_iron_from_steel_bolts", stack("bolt_steel"), 6)) return;
        if (!checkIngredientCount(helper, "plate_cast_iron_from_steel_bolts", stack("plate_iron"), 3)) return;

        if (!checkResult(helper, "coil_gold_from_iron_ingot", "hbm:coil_gold", 1)) return;
        if (!checkResult(helper, "coil_gold_from_steel_ingot", "hbm:coil_gold", 1)) return;
        if (!checkIngredientCount(helper, "coil_gold_from_iron_ingot", stack("wire_fine_gold"), 8)) return;
        if (!checkIngredientCount(helper, "coil_gold_from_iron_ingot", new ItemStack(Items.IRON_INGOT), 1)) return;
        if (!checkIngredientCount(helper, "coil_gold_from_steel_ingot", stack("wire_fine_gold"), 8)) return;
        if (!checkIngredientCount(helper, "coil_gold_from_steel_ingot", stack("ingot_steel"), 1)) return;

        if (!checkResult(helper, "coil_gold_torus_from_iron_plate", "hbm:coil_gold_torus", 2)) return;
        if (!checkResult(helper, "coil_gold_torus_from_steel_plate", "hbm:coil_gold_torus", 2)) return;
        if (!checkIngredientCount(helper, "coil_gold_torus_from_iron_plate", stack("coil_gold"), 4)) return;
        if (!checkIngredientCount(helper, "coil_gold_torus_from_iron_plate", stack("plate_iron"), 1)) return;
        if (!checkIngredientCount(helper, "coil_gold_torus_from_steel_plate", stack("coil_gold"), 4)) return;
        if (!checkIngredientCount(helper, "coil_gold_torus_from_steel_plate", stack("plate_steel"), 1)) return;

        if (!checkResult(helper, "gold_ingot_from_wire_fine", "minecraft:gold_ingot", 1)) return;
        if (!checkIngredientCount(helper, "gold_ingot_from_wire_fine", stack("wire_fine_gold"), 9)) return;

        if (!checkResult(helper, "crt_display", "hbm:crt_display", 4)) return;
        if (!checkIngredientCount(helper, "crt_display", stack("powder_aluminium"), 1)) return;
        if (!checkIngredientCount(helper, "crt_display", stack("plate_steel"), 2)) return;
        if (!checkIngredientCount(helper, "crt_display", new ItemStack(Items.GLASS_PANE), 1)) return;
        if (!checkIngredientCount(helper, "crt_display", stack("circuit_vacuum_tube"), 1)) return;

        for (String name : RECIPES) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(name)).orElse(null);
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
                for (ItemStack match : matching) {
                    if (match.isEmpty() || match.getItem() == Items.AIR) {
                        helper.fail("Empty ingredient stack in " + name);
                        return;
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilGoldWireRecipe(GameTestHelper helper) {
        Item wire = Parts2Registration.item("wire_fine_gold");
        boolean found = false;
        for (AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() != 1 || !recipe.output.get(0).stack.is(wire)
                    || recipe.output.get(0).stack.getCount() != 8) continue;
            found = true;
            if (recipe.tierLower != 4) {
                helper.fail("Gold wire anvil recipe has the wrong tier");
                return;
            }
            boolean goldIngot = false;
            for (int i = 0; i < recipe.input.size(); i++) {
                if (recipe.input.get(i).matches(new ItemStack(Items.GOLD_INGOT))) goldIngot = true;
            }
            if (!goldIngot || recipe.input.size() != 1) {
                helper.fail("Gold wire anvil recipe does not consume one gold ingot");
                return;
            }
        }
        if (!found) {
            helper.fail("Missing anvil gold wire recipe");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void documentedAbsentContentStaysAbsent(GameTestHelper helper) {
        String[] absent = {
                "plate_cast_bismuth", "plate_cast_red_copper", "plate_cast_beryllium", "plate_cast_cobalt",
                "bolt_iron", "bolt_red_copper", "bolt_bismuth",
                "shell_iron", "shell_lead"};
        for (String name : absent) {
            if (Parts2Registration.item(name) != null || BuiltInRegistries.ITEM.get(id(name)) != Items.AIR) {
                helper.fail("Documented absent item is registered: " + name);
                return;
            }
            if (hasRecipeOutput(helper, id(name))) {
                helper.fail("Documented absent item has a recipe: " + name);
                return;
            }
        }
        // centrifuge_element left this list in the recipes2b slice: ass.centrifugetower is ported.
        for (String name : new String[]{"turbine_titanium", "shell_steel", "plate_cast_gold"}) {
            if (hasRecipeOutput(helper, id(name))) {
                helper.fail("Documented creative-only item has a recipe: " + name);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeEntries(GameTestHelper helper) {
        List<Item> items = Parts2Registration.creativeItems();
        if (items.size() != 22) {
            helper.fail("Expected 22 creative entries, got " + items.size());
            return;
        }
        for (String name : itemNames()) {
            Item item = Parts2Registration.item(name);
            if (item == null || !items.contains(item)) {
                helper.fail("Missing creative entry for " + name);
                return;
            }
        }
        helper.succeed();
    }

    private static List<String> itemNames() {
        List<String> names = new ArrayList<>();
        for (BoltMaterial material : BoltMaterial.values()) names.add(material.id());
        for (CastPlateMaterial material : CastPlateMaterial.values()) names.add(material.id());
        for (ShellMaterial material : ShellMaterial.values()) names.add(material.id());
        names.add("wire_fine_gold");
        names.add("wire_dense_gold");
        for (String name : COMPONENTS) names.add(name);
        return names;
    }

    private static boolean checkItem(GameTestHelper helper, String name) {
        Item item = BuiltInRegistries.ITEM.get(id(name));
        if (item == Items.AIR || item != Parts2Registration.item(name)) {
            helper.fail("Missing item " + name);
            return false;
        }
        if (!BuiltInRegistries.ITEM.getKey(item).equals(id(name))) {
            helper.fail("Wrong registry name for " + name);
            return false;
        }
        if (new ItemStack(item).getMaxStackSize() != 64) {
            helper.fail("Wrong stack size for " + name);
            return false;
        }
        return true;
    }

    private static boolean checkPalette(GameTestHelper helper, BoltMaterial material, int light, int dark, int molten) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark || material.moltenColor() != molten) {
            helper.fail("Colours changed for " + material.id());
            return false;
        }
        return true;
    }

    private static boolean checkPalette(GameTestHelper helper, CastPlateMaterial material, int light, int dark, int molten) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark || material.moltenColor() != molten) {
            helper.fail("Colours changed for " + material.id());
            return false;
        }
        return true;
    }

    private static boolean checkPalette(GameTestHelper helper, ShellMaterial material, int light, int dark, int molten) {
        if (material.solidColorLight() != light || material.solidColorDark() != dark || material.moltenColor() != molten) {
            helper.fail("Colours changed for " + material.id());
            return false;
        }
        return true;
    }

    private static boolean checkTint(GameTestHelper helper, String name, int expected) {
        Item item = Parts2Registration.item(name);
        if (item == null) {
            helper.fail("Missing item for tint check " + name);
            return false;
        }
        if (Parts2Registration.tint(new ItemStack(item), 0) != expected) {
            helper.fail("Wrong tint for " + name);
            return false;
        }
        return true;
    }

    private static boolean checkResult(GameTestHelper helper, String name, String itemId, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return false;
        }
        Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation(itemId));
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (expected == Items.AIR || result.getItem() != expected || result.getCount() != count) {
            helper.fail("Incorrect result for " + name);
            return false;
        }
        return true;
    }

    private static boolean checkIngredientCount(GameTestHelper helper, String name, ItemStack expected, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(name)).orElse(null);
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

    private static boolean hasRecipeOutput(GameTestHelper helper, ResourceLocation output) {
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.isEmpty() && BuiltInRegistries.ITEM.getKey(result.getItem()).equals(output)) return true;
        }
        return false;
    }

    private static ItemStack stack(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id(name)));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
