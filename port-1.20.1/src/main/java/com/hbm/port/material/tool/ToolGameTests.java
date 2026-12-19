package com.hbm.port.material.tool;

import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the steel, titanium and cobalt tool sets: registration, the original 1.7.10
 * material stats, attack damage and speed, repair tags, recipes, creative entries, resources, the
 * vanilla tool actions and the item class family.
 *
 * <p>The HBM ability layer lives in {@code com.hbm.port.material.tool.ability} and is tested by
 * {@code AbilityGameTests}: each tool's ability list, RECURSION/HAMMER shaping, SILK/LUCK harvest,
 * BEHEADER/STUN and the right-click activation path. Attack damage, speed, durability and
 * enchantability must stay exactly as they were before the ability layer was added.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ToolGameTests {
    private static final String[] METALS = {"steel", "titanium", "cobalt"};
    private static final String[] TOOLS = {"sword", "pickaxe", "axe", "shovel", "hoe"};
    /** 1.7.10 ToolMaterial uses; MainRegistry:115-121. */
    private static final int[] USES = {750, 1000, 750};
    private static final float[] SPEED = {8.0F, 9.0F, 9.0F};
    private static final int[] ENCHANTMENT = {10, 15, 60};
    private static final int HARVEST_LEVEL = 3;
    /** Original ItemSwordAbility/ItemToolAbility totals; hoes keep the vanilla hoe total of 1. */
    private static final float[][] TOTAL_DAMAGE = {
            {6.0F, 4.0F, 5.0F, 3.0F, 1.0F},
            {6.5F, 4.5F, 5.5F, 3.5F, 1.0F},
            {12.0F, 4.0F, 6.0F, 3.5F, 1.0F}};
    /** Vanilla 1.20.1 diamond attack speed of each class; 1.7.10 had no attack speed. */
    private static final float[] ATTACK_SPEED = {
            ToolRegistration.SWORD_SPEED, ToolRegistration.PICKAXE_SPEED, ToolRegistration.AXE_SPEED,
            ToolRegistration.SHOVEL_SPEED, ToolRegistration.HOE_SPEED};
    private static final String[][] PATTERNS = {
            {"X", "X", "#"},
            {"XXX", " # ", " # "},
            {"XX", "X#", " #"},
            {"X", "#", "#"},
            {"XX", " #", " #"}};
    private static final int[] INGOT_COUNT = {2, 3, 3, 1, 2};
    private static final int[] STICK_COUNT = {1, 2, 2, 2, 2};

    @GameTest(template = "empty")
    public static void toolItemsRegistered(GameTestHelper helper) {
        for (int material = 0; material < METALS.length; material++) {
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = METALS[material] + "_" + TOOLS[tool];
                Item item = ToolRegistration.item(name);
                if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name)) != item) {
                    helper.fail("Missing tool item " + name);
                    return;
                }
                if (!expectedClass(tool).isInstance(item)) {
                    helper.fail(name + " is not a " + expectedClass(tool).getSimpleName());
                    return;
                }
                ItemStack stack = new ItemStack(item);
                if (stack.getMaxStackSize() != 1 || !stack.isDamageableItem()) {
                    helper.fail(name + " is not a single damageable item");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolTiersMatchOriginal(GameTestHelper helper) {
        HbmToolMaterial[] materials = {ToolRegistration.STEEL, ToolRegistration.TITANIUM, ToolRegistration.COBALT};
        for (int material = 0; material < METALS.length; material++) {
            HbmToolMaterial tier = materials[material];
            if (tier.getUses() != USES[material] || tier.getSpeed() != SPEED[material]
                    || tier.getAttackDamageBonus() != 0F || tier.getLevel() != HARVEST_LEVEL
                    || tier.getEnchantmentValue() != ENCHANTMENT[material]) {
                helper.fail("Tool material stats changed for " + METALS[material]);
                return;
            }
            if (!tier.repairTag().location().equals(new ResourceLocation("forge", "ingots/" + METALS[material]))) {
                helper.fail("Wrong repair tag for " + METALS[material]);
                return;
            }
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = METALS[material] + "_" + TOOLS[tool];
                Item item = ToolRegistration.item(name);
                if (item.getMaxDamage() != USES[material] || item.getEnchantmentValue() != ENCHANTMENT[material]) {
                    helper.fail("Durability or enchantability does not match the original for " + name);
                    return;
                }
                if (!(item instanceof TieredItem tiered) || tiered.getTier() != tier
                        || tiered.getTier().getLevel() != HARVEST_LEVEL) {
                    helper.fail("Wrong tier or harvest level for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolAttackStatsMatchOriginal(GameTestHelper helper) {
        for (int material = 0; material < METALS.length; material++) {
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = METALS[material] + "_" + TOOLS[tool];
                Item item = ToolRegistration.item(name);
                Multimap<Attribute, AttributeModifier> modifiers =
                        item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND);
                double damage = amount(modifiers, Attributes.ATTACK_DAMAGE);
                double speed = amount(modifiers, Attributes.ATTACK_SPEED);
                if (Math.abs(damage + 1.0 - TOTAL_DAMAGE[material][tool]) > 1.0E-4) {
                    helper.fail("Attack damage for " + name + " is " + (damage + 1.0)
                            + ", expected " + TOTAL_DAMAGE[material][tool]);
                    return;
                }
                if (Math.abs(speed - ATTACK_SPEED[tool]) > 1.0E-4) {
                    helper.fail("Attack speed for " + name + " is " + speed + ", expected " + ATTACK_SPEED[tool]);
                    return;
                }
                if (modifiers.size() != 2 || !modifiers.get(Attributes.MOVEMENT_SPEED).isEmpty()) {
                    helper.fail(name + " has unexpected attribute modifiers");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolRepairIngredients(GameTestHelper helper) {
        HbmToolMaterial[] materials = {ToolRegistration.STEEL, ToolRegistration.TITANIUM, ToolRegistration.COBALT};
        Item[] ingots = {item("ingot_steel"), item("ingot_titanium"), item("ingot_cobalt")};
        for (int material = 0; material < METALS.length; material++) {
            Ingredient repair = materials[material].getRepairIngredient();
            if (repair.isEmpty() || !repair.test(new ItemStack(ingots[material]))) {
                helper.fail("Repair ingredient does not accept the " + METALS[material] + " ingot");
                return;
            }
            for (int other = 0; other < ingots.length; other++) {
                if (other != material && repair.test(new ItemStack(ingots[other]))) {
                    helper.fail("Repair ingredient for " + METALS[material] + " accepts the wrong ingot");
                    return;
                }
            }
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = METALS[material] + "_" + TOOLS[tool];
                ItemStack stack = new ItemStack(ToolRegistration.item(name));
                if (!ToolRegistration.item(name).isValidRepairItem(stack, new ItemStack(ingots[material]))
                        || ToolRegistration.item(name).isValidRepairItem(stack,
                                new ItemStack(ingots[(material + 1) % ingots.length]))) {
                    helper.fail("Repair check is wrong for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolRecipes(GameTestHelper helper) {
        Item[] ingots = {item("ingot_steel"), item("ingot_titanium"), item("ingot_cobalt")};
        for (int material = 0; material < METALS.length; material++) {
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = METALS[material] + "_" + TOOLS[tool];
                if (!checkRecipe(helper, name, PATTERNS[tool], new ItemStack(ingots[material]),
                        new ItemStack(Items.STICK), new ItemStack(ToolRegistration.item(name)),
                        INGOT_COUNT[tool], STICK_COUNT[tool], new ItemStack(item("ingot_copper")))) {
                    return;
                }
            }
        }
        helper.succeed();
    }

    /** Every tool item declared in the original {@code ModItems} (pickaxe/axe/shovel/hoe/sword). */
    private static final String[] ORIGINAL_TOOLS = {
            "alloy_axe", "alloy_hoe", "alloy_pickaxe", "alloy_shovel", "alloy_sword", "big_sword",
            "bismuth_axe", "bismuth_pickaxe", "chlorophyte_axe", "chlorophyte_pickaxe", "cmb_axe",
            "cmb_hoe", "cmb_pickaxe", "cmb_shovel", "cmb_sword", "cobalt_axe", "cobalt_decorated_axe",
            "cobalt_decorated_hoe", "cobalt_decorated_pickaxe", "cobalt_decorated_shovel",
            "cobalt_decorated_sword", "cobalt_hoe", "cobalt_pickaxe", "cobalt_shovel", "cobalt_sword",
            "desh_axe", "desh_hoe", "desh_pickaxe", "desh_shovel", "desh_sword", "dnt_sword",
            "dwarven_pickaxe", "elec_axe", "elec_pickaxe", "elec_shovel", "elec_sword", "mese_axe",
            "mese_pickaxe", "meteorite_sword", "redstone_sword", "schrabidium_axe", "schrabidium_hoe",
            "schrabidium_pickaxe", "schrabidium_shovel", "schrabidium_sword", "shimmer_axe",
            "starmetal_axe", "starmetal_hoe", "starmetal_pickaxe", "starmetal_shovel", "starmetal_sword",
            "steel_axe", "steel_hoe", "steel_pickaxe", "steel_shovel", "steel_sword", "titanium_axe",
            "titanium_hoe", "titanium_pickaxe", "titanium_shovel", "titanium_sword", "volcanic_axe",
            "volcanic_pickaxe"};

    /**
     * Snapshot of the original tools the port does not register. The deprecated alloy set is
     * deliberately dropped; the rest are known gaps (their renderers exist, the items do not).
     * Registering one of them, or losing any other tool, must update this set.
     */
    private static final java.util.Set<String> KNOWN_ABSENT_TOOLS = java.util.Set.of(
            "alloy_axe", "alloy_hoe", "alloy_pickaxe", "alloy_shovel", "alloy_sword",
            "bismuth_axe", "bismuth_pickaxe", "chlorophyte_axe", "chlorophyte_pickaxe", "dnt_sword",
            "mese_axe", "shimmer_axe", "volcanic_axe", "volcanic_pickaxe");

    @GameTest(template = "empty")
    public static void originalToolsAreRegisteredOrDocumented(GameTestHelper helper) {
        java.util.Set<String> missing = new java.util.TreeSet<>();
        for (String id : ORIGINAL_TOOLS) {
            if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) missing.add(id);
        }
        if (!missing.equals(new java.util.TreeSet<>(KNOWN_ABSENT_TOOLS))) {
            helper.fail("Absent original tools changed: " + missing);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolCreativeEntries(GameTestHelper helper) {
        List<Item> creative = ToolRegistration.creativeItems();
        if (creative.size() != 15 || new HashSet<>(creative).size() != 15) {
            helper.fail("Expected 15 unique creative tool entries, got " + creative.size());
            return;
        }
        for (String metal : METALS) {
            for (String tool : TOOLS) {
                String name = metal + "_" + tool;
                if (!creative.contains(ToolRegistration.item(name))) {
                    helper.fail("Missing creative entry for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolResources(GameTestHelper helper) {
        for (String metal : METALS) {
            for (String tool : TOOLS) {
                String name = metal + "_" + tool;
                if (!hasResource("/assets/hbm/textures/item/" + name + ".png")) {
                    helper.fail("Missing item texture for " + name);
                    return;
                }
                String model = readResource("/assets/hbm/models/item/" + name + ".json");
                // clientitems1: transformer-mapped tools use builtin/entity models (BEWLR)
                // and keep the item texture as the particle texture.
                if (model == null || !(model.contains("\"layer0\": \"hbm:item/" + name + "\"")
                        || model.contains("\"particle\": \"hbm:item/" + name + "\""))) {
                    helper.fail("Missing or wrong item model for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolClassesAndVanillaActions(GameTestHelper helper) {
        for (int tool = 0; tool < TOOLS.length; tool++) {
            for (String metal : METALS) {
                String name = metal + "_" + TOOLS[tool];
                Item item = ToolRegistration.item(name);
                if (item.getClass() != expectedClass(tool)) {
                    helper.fail(name + " has an unexpected class " + item.getClass().getSimpleName());
                    return;
                }
                ItemStack stack = new ItemStack(item);
                if (!item.canPerformAction(stack, ownAction(tool))) {
                    helper.fail(name + " lost its vanilla " + TOOLS[tool] + " action");
                    return;
                }
                for (int other = 0; other < TOOLS.length; other++) {
                    if (other == tool) continue;
                    if (item.canPerformAction(stack, ownAction(other))) {
                        helper.fail(name + " performs the foreign action " + TOOLS[other]);
                        return;
                    }
                }
            }
        }
        helper.succeed();
    }

    static Class<?> expectedClass(int tool) {
        return switch (tool) {
            case 0 -> HbmSwordItem.class;
            case 1 -> HbmPickaxeItem.class;
            case 2 -> HbmAxeItem.class;
            case 3 -> HbmShovelItem.class;
            case 4 -> HoeItem.class;
            default -> throw new IllegalArgumentException("Unknown tool " + tool);
        };
    }

    private static ToolAction ownAction(int tool) {
        return switch (tool) {
            case 0 -> ToolActions.SWORD_DIG;
            case 1 -> ToolActions.PICKAXE_DIG;
            case 2 -> ToolActions.AXE_DIG;
            case 3 -> ToolActions.SHOVEL_DIG;
            case 4 -> ToolActions.HOE_TILL;
            default -> throw new IllegalArgumentException("Unknown tool " + tool);
        };
    }

    private static double amount(Multimap<Attribute, AttributeModifier> modifiers, Attribute attribute) {
        double total = 0;
        for (AttributeModifier modifier : modifiers.get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) total += modifier.getAmount();
        }
        return total;
    }

    /**
     * Checks the shaped pattern, the assembled result and the exact number of ingots and sticks.
     * Placing a foreign ingot in the first slot then proves the tag does not accept a substitute.
     */
    private static boolean checkRecipe(GameTestHelper helper, String name, String[] pattern, ItemStack ingot,
            ItemStack stick, ItemStack expected, int ingotCount, int stickCount, ItemStack wrongItem) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name))
                .orElse(null);
        if (!(recipe instanceof ShapedRecipe shaped)) {
            helper.fail("Missing shaped recipe " + name);
            return false;
        }
        if (shaped.getWidth() != pattern[0].length() || shaped.getHeight() != pattern.length) {
            helper.fail("Wrong pattern size for " + name);
            return false;
        }
        List<Ingredient> ingredients = shaped.getIngredients();
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                Ingredient actual = ingredients.get(col + row * shaped.getWidth());
                if (key == ' ') {
                    if (!actual.isEmpty()) {
                        helper.fail("Recipe " + name + " is not empty at " + col + "," + row);
                        return false;
                    }
                } else if (!actual.test(key == 'X' ? ingot : stick)) {
                    helper.fail("Recipe " + name + " has the wrong ingredient at " + col + "," + row);
                    return false;
                }
            }
        }
        int foundIngots = 0;
        int foundSticks = 0;
        for (Ingredient ingredient : ingredients) {
            if (ingredient.test(ingot)) foundIngots++;
            if (ingredient.test(stick)) foundSticks++;
        }
        if (foundIngots != ingotCount || foundSticks != stickCount) {
            helper.fail("Recipe " + name + " uses " + foundIngots + " ingots and " + foundSticks + " sticks");
            return false;
        }
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                if (key == ' ') continue;
                grid.setItem(col + row * 3, (key == 'X' ? ingot : stick).copy());
            }
        }
        if (!shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " does not match its own pattern");
            return false;
        }
        ItemStack result = shaped.assemble(grid, helper.getLevel().registryAccess());
        if (!ItemStack.isSameItem(result, expected) || result.getCount() != 1) {
            helper.fail("Wrong result for " + name);
            return false;
        }
        grid.setItem(0, wrongItem.copy());
        if (shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " accepted " + wrongItem.getItem());
            return false;
        }
        return true;
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name));
    }

    private static boolean hasResource(String path) {
        try (InputStream stream = ToolGameTests.class.getResourceAsStream(path)) {
            return stream != null;
        } catch (IOException exception) {
            return false;
        }
    }

    private static String readResource(String path) {
        try (InputStream stream = ToolGameTests.class.getResourceAsStream(path)) {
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
}
