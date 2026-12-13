package com.hbm.port.material.armor;

import com.hbm.port.HbmPort;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the armor sets added by {@link ArmorSetRegistration}.
 *
 * <p>Every item is checked against the 1.7.10 values copied from {@code MainRegistry} and
 * {@code ModItemsArmor}: slot, armor points, max damage, material, exact armor layer path and
 * repair item. The recipes are checked against the original {@code ArmorRecipes} patterns and
 * ingredient counts; the sets whose recipe needs a material the port does not have must have no
 * recipe at all.</p>
 *
 * <p>The equip test uses a mock player and the vanilla {@link CombatRules} absorption formula
 * for 10 damage: a full 20-point set turns it into 4, removing the chestplate (12 points) turns
 * it into 7.2 and removing everything returns the full 10. That is the same calculation
 * {@code LivingEntity.actuallyHurt} performs for these items.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorSetGameTests {
    private record PieceDef(String name, ArmorItem.Type type, EquipmentSlot slot, int defense, int durability,
            String texture) { }

    private record SetDef(String material, int durabilityFactor, int enchantment, String repair,
            List<PieceDef> pieces) { }

    private static final List<SetDef> SETS = List.of(
            new SetDef("paa", 75, 25, "plate_paa", List.of(
                    piece("paa_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 8, 1200, "paa_1"),
                    piece("paa_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 6, 1125, "paa_2"),
                    piece("paa_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 3, 975, "paa_1"))),
            new SetDef("security", 100, 15, "plate_kevlar", List.of(
                    piece("security_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD, 3, 1100, "security_1"),
                    piece("security_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 8, 1600, "security_1"),
                    piece("security_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 6, 1500, "security_2"),
                    piece("security_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 3, 1300, "security_1"))),
            new SetDef("bismuth", 100, 100, "plate_bismuth", List.of(
                    piece("bismuth_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD, 3, 1100, "starmetal_1"),
                    piece("bismuth_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 8, 1600, "starmetal_2"),
                    piece("bismuth_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 6, 1500, "starmetal_1"),
                    piece("bismuth_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 3, 1300, "starmetal_1"))),
            new SetDef("liquidator", 750, 10, "plate_lead", List.of(
                    piece("liquidator_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD, 3, 8250, "liquidator_helmet"),
                    piece("liquidator_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 8, 12000, "liquidator_1"),
                    piece("liquidator_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 6, 11250, "liquidator_2"),
                    piece("liquidator_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 3, 9750, "liquidator_1"))),
            new SetDef("dieselsuit", 150, 0, "plate_copper", List.of(
                    piece("dieselsuit_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD, 3, 1650, "starmetal_1"),
                    piece("dieselsuit_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 8, 2400, "starmetal_1"),
                    piece("dieselsuit_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 6, 2250, "starmetal_2"),
                    piece("dieselsuit_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 3, 1950, "starmetal_1"))),
            new SetDef("alloy", 40, 12, null, List.of(
                    piece("alloy_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD, 3, 440, "alloy_1"),
                    piece("alloy_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 8, 640, "alloy_1"),
                    piece("alloy_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 6, 600, "alloy_2"),
                    piece("alloy_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 3, 520, "alloy_1"))),
            new SetDef("robes", 15, 12, null, List.of(
                    piece("robes_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD, 2, 165, "robes_1"),
                    piece("robes_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST, 5, 240, "robes_1"),
                    piece("robes_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 4, 225, "robes_2"),
                    piece("robes_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET, 1, 195, "robes_1"))),
            new SetDef("zirconium", 1000, 1000, "ingot_zirconium", List.of(
                    piece("zirconium_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS, 3, 15000, "zirconium_2"))));

    private static PieceDef piece(String name, ArmorItem.Type type, EquipmentSlot slot, int defense,
            int durability, String texture) {
        return new PieceDef(name, type, slot, defense, durability, texture);
    }

    @GameTest(template = "empty")
    public static void armorSetItemsAndSlots(GameTestHelper helper) {
        for (SetDef set : SETS) {
            if (set.pieces.size() != expectedCount(set.material)) {
                helper.fail("The " + set.material + " set has " + set.pieces.size() + " pieces");
                return;
            }
            for (PieceDef piece : set.pieces) {
                Item item = ArmorSetRegistration.item(piece.name);
                if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", piece.name)) != item) {
                    helper.fail("Missing armor item " + piece.name);
                    return;
                }
                if (!(item instanceof ArmorItem armor)) {
                    helper.fail(piece.name + " is not an ArmorItem");
                    return;
                }
                if (armor.getType() != piece.type || armor.getEquipmentSlot() != piece.slot) {
                    helper.fail(piece.name + " is in the wrong armor slot");
                    return;
                }
                if (new ItemStack(item).getMaxStackSize() != 1) {
                    helper.fail(piece.name + " does not stack to one");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetStatsMatchOriginal(GameTestHelper helper) {
        for (SetDef set : SETS) {
            HbmArmorMaterial material = ArmorSetRegistration.material(set.material);
            if (material == null) {
                helper.fail("Missing armor material " + set.material);
                return;
            }
            if (material.getDurabilityMultiplier() != set.durabilityFactor
                    || material.getEnchantmentValue() != set.enchantment
                    || material.getToughness() != 0F || material.getKnockbackResistance() != 0F
                    || material.getEquipSound() != SoundEvents.ARMOR_EQUIP_IRON) {
                helper.fail("Armor material stats changed for " + set.material);
                return;
            }
            for (PieceDef piece : set.pieces) {
                ArmorItem armor = (ArmorItem) ArmorSetRegistration.item(piece.name);
                if (armor.getMaxDamage() != piece.durability || armor.getDefense() != piece.defense
                        || armor.getMaterial() != material) {
                    helper.fail("Stats do not match the original for " + piece.name
                            + " (durability " + armor.getMaxDamage() + ", defense " + armor.getDefense() + ")");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetTextures(GameTestHelper helper) {
        for (SetDef set : SETS) {
            for (PieceDef piece : set.pieces) {
                Item item = ArmorSetRegistration.item(piece.name);
                String expected = "hbm:textures/armor/" + piece.texture + ".png";
                String actual = ((HbmArmorItem) item).getArmorTexture(new ItemStack(item), null, piece.slot, null);
                if (!expected.equals(actual)) {
                    helper.fail("Wrong armor layer for " + piece.name + " (" + actual + ")");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetRepairIngredients(GameTestHelper helper) {
        for (SetDef set : SETS) {
            HbmArmorMaterial material = ArmorSetRegistration.material(set.material);
            Ingredient repair = material.getRepairIngredient();
            if (set.repair == null) {
                if (!repair.isEmpty()) {
                    helper.fail("The " + set.material + " set must have no repair item");
                    return;
                }
                continue;
            }
            Item repairItem = item(set.repair);
            if (repairItem == null || repair.isEmpty() || !repair.test(new ItemStack(repairItem))) {
                helper.fail("Repair ingredient does not accept " + set.repair);
                return;
            }
            if (repair.test(new ItemStack(Items.DIRT))) {
                helper.fail("Repair ingredient accepts dirt for " + set.material);
                return;
            }
            for (PieceDef piece : set.pieces) {
                ArmorItem armor = (ArmorItem) ArmorSetRegistration.item(piece.name);
                if (!armor.isValidRepairItem(new ItemStack(armor), new ItemStack(repairItem))
                        || armor.isValidRepairItem(new ItemStack(armor), new ItemStack(Items.DIRT))) {
                    helper.fail("Armor repair check is wrong for " + piece.name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetPieceCounts(GameTestHelper helper) {
        int total = 0;
        for (SetDef set : SETS) {
            if (set.pieces.size() != expectedCount(set.material)) {
                helper.fail("The " + set.material + " set does not have its original piece count");
                return;
            }
            total += set.pieces.size();
        }
        if (SETS.size() != 8 || total != 28 || ArmorSetRegistration.creativeItems().size() != 28) {
            helper.fail("Expected 8 sets and 28 armor items, got " + SETS.size() + " and " + total);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetCreativeEntries(GameTestHelper helper) {
        List<Item> creative = ArmorSetRegistration.creativeItems();
        if (creative.size() != 28 || new HashSet<>(creative).size() != 28) {
            helper.fail("Expected 28 unique creative entries, got " + creative.size());
            return;
        }
        for (SetDef set : SETS) {
            for (PieceDef piece : set.pieces) {
                if (!creative.contains(ArmorSetRegistration.item(piece.name))) {
                    helper.fail("Missing creative entry for " + piece.name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetRecipes(GameTestHelper helper) {
        ItemStack paaPlate = new ItemStack(ArmorSetRegistration.item("paa_plate"));
        if (!checkRecipe(helper, "paa_plate", new String[]{"E E", "NEN", "ENE"},
                Map.of('E', new ItemStack(item("plate_paa")), 'N', new ItemStack(item("neutron_reflector"))),
                paaPlate, Map.of(new ItemStack(item("plate_paa")), 5,
                        new ItemStack(item("neutron_reflector")), 3), new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "paa_legs", new String[]{"EEE", "N N", "E E"},
                Map.of('E', new ItemStack(item("plate_paa")), 'N', new ItemStack(item("neutron_reflector"))),
                new ItemStack(ArmorSetRegistration.item("paa_legs")),
                Map.of(new ItemStack(item("plate_paa")), 5,
                        new ItemStack(item("neutron_reflector")), 2), new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "paa_boots", new String[]{"E E", "N N"},
                Map.of('E', new ItemStack(item("plate_paa")), 'N', new ItemStack(item("neutron_reflector"))),
                new ItemStack(ArmorSetRegistration.item("paa_boots")),
                Map.of(new ItemStack(item("plate_paa")), 2,
                        new ItemStack(item("neutron_reflector")), 2), new ItemStack(Items.DIRT))) return;

        ItemStack wool = new ItemStack(Items.RED_WOOL);
        ItemStack steel = new ItemStack(HbmPort.INGOT_STEEL.get());
        ItemStack circuit = new ItemStack(item("circuit_analog"));
        ItemStack motor = new ItemStack(item("motor"));
        ItemStack diesel = new ItemStack(item("machine_diesel"));
        if (!checkRecipe(helper, "dieselsuit_helmet", new String[]{"W W", "W W", "SCS"},
                Map.of('W', wool, 'S', steel, 'C', circuit),
                new ItemStack(ArmorSetRegistration.item("dieselsuit_helmet")),
                Map.of(wool, 4, steel, 2, circuit, 1), new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "dieselsuit_plate", new String[]{"W W", "CDC", "SWS"},
                Map.of('W', wool, 'C', circuit, 'D', diesel, 'S', steel),
                new ItemStack(ArmorSetRegistration.item("dieselsuit_plate")),
                Map.of(wool, 3, circuit, 2, diesel, 1, steel, 2), new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "dieselsuit_legs", new String[]{"M M", "S S", "W W"},
                Map.of('M', motor, 'S', steel, 'W', wool),
                new ItemStack(ArmorSetRegistration.item("dieselsuit_legs")),
                Map.of(motor, 2, steel, 2, wool, 2), new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "dieselsuit_boots", new String[]{"W W", "S S"},
                Map.of('W', wool, 'S', steel),
                new ItemStack(ArmorSetRegistration.item("dieselsuit_boots")),
                Map.of(wool, 2, steel, 2), new ItemStack(Items.DIRT))) return;

        ItemStack zirconium = new ItemStack(item("ingot_zirconium"));
        if (!checkRecipe(helper, "zirconium_legs", new String[]{"EEE", "E E", "E E"},
                Map.of('E', zirconium), new ItemStack(ArmorSetRegistration.item("zirconium_legs")),
                Map.of(zirconium, 7), new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "bismuth_boots", new String[]{"W W", "P P"},
                Map.of('W', new ItemStack(item("wire_fine_gold")), 'P', new ItemStack(item("plate_bismuth"))),
                new ItemStack(ArmorSetRegistration.item("bismuth_boots")),
                Map.of(new ItemStack(item("wire_fine_gold")), 2, new ItemStack(item("plate_bismuth")), 2),
                new ItemStack(Items.DIRT))) return;

        for (String skipped : new String[]{
                "security_helmet", "security_plate", "security_legs", "security_boots",
                "bismuth_helmet", "bismuth_plate", "bismuth_legs",
                "liquidator_helmet", "liquidator_plate", "liquidator_legs", "liquidator_boots",
                "alloy_helmet", "alloy_plate", "alloy_legs", "alloy_boots",
                "robes_helmet", "robes_plate", "robes_legs", "robes_boots"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", skipped)).isPresent()) {
                helper.fail("Skipped recipe " + skipped + " was added");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorSetEquipAndDamageAbsorption(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        for (PieceDef piece : SETS.get(1).pieces) {
            player.setItemSlot(piece.slot, new ItemStack(ArmorSetRegistration.item(piece.name)));
        }
        int armor = equippedArmor(player);
        if (armor != 20) {
            helper.fail("Full security set gives " + armor + " armor instead of 20");
            return;
        }
        if (Math.abs(CombatRules.getDamageAfterAbsorb(10F, 20F, 0F) - 4F) > 1.0E-4F) {
            helper.fail("20 armor no longer absorbs 10 damage down to 4");
            return;
        }
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        armor = equippedArmor(player);
        if (armor != 12) {
            helper.fail("Removing the chestplate should leave 12 armor, got " + armor);
            return;
        }
        if (Math.abs(CombatRules.getDamageAfterAbsorb(10F, 12F, 0F) - 7.2F) > 1.0E-4F) {
            helper.fail("12 armor no longer absorbs 10 damage down to 7.2");
            return;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        armor = equippedArmor(player);
        if (armor != 0 || Math.abs(CombatRules.getDamageAfterAbsorb(10F, 0F, 0F) - 10F) > 1.0E-4F) {
            helper.fail("Unequipping the set no longer returns the full damage");
            return;
        }
        helper.succeed();
    }

    /**
     * The mock player is not ticked, so the vanilla armor attribute has not been recomputed yet;
     * summing the equipped pieces is exactly what {@code LivingEntity.handleEquipmentChanges}
     * would put into the attribute on the next tick.
     */
    private static int equippedArmor(Player player) {
        int armor = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).getItem() instanceof ArmorItem item) armor += item.getDefense();
        }
        return armor;
    }

    private static int expectedCount(String material) {
        return switch (material) {
            case "paa" -> 3;
            case "zirconium" -> 1;
            default -> 4;
        };
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name));
    }

    /** Mirrors {@code ArmorGameTests}: exact pattern, exact result, exact ingredient counts, no substitutes. */
    private static boolean checkRecipe(GameTestHelper helper, String name, String[] pattern,
            Map<Character, ItemStack> keys, ItemStack expected, Map<ItemStack, Integer> counts, ItemStack wrongItem) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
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
                } else if (!actual.test(keys.get(key))) {
                    helper.fail("Recipe " + name + " has the wrong ingredient at " + col + "," + row);
                    return false;
                }
            }
        }
        if (!shaped.matches(grid(keys, pattern), helper.getLevel())) {
            helper.fail("Recipe " + name + " does not match its own pattern");
            return false;
        }
        ItemStack result = shaped.assemble(grid(keys, pattern), helper.getLevel().registryAccess());
        if (!ItemStack.isSameItem(result, expected) || result.getCount() != expected.getCount()) {
            helper.fail("Wrong result for " + name);
            return false;
        }
        for (Map.Entry<ItemStack, Integer> entry : counts.entrySet()) {
            int found = 0;
            for (Ingredient ingredient : shaped.getIngredients()) {
                if (ingredient.test(entry.getKey())) found++;
            }
            if (found != entry.getValue()) {
                helper.fail("Recipe " + name + " uses " + entry.getKey().getItem() + " " + found
                        + " times, expected " + entry.getValue());
                return false;
            }
        }
        TransientCraftingContainer wrongGrid = grid(keys, pattern);
        wrongGrid.setItem(0, wrongItem.copy());
        if (shaped.matches(wrongGrid, helper.getLevel())) {
            helper.fail("Recipe " + name + " accepted " + wrongItem.getItem());
            return false;
        }
        return true;
    }

    private static TransientCraftingContainer grid(Map<Character, ItemStack> keys, String[] pattern) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                if (key != ' ') grid.setItem(col + row * 3, keys.get(key).copy());
            }
        }
        return grid;
    }
}
