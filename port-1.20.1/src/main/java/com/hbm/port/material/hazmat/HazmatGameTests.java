package com.hbm.port.material.hazmat;

import com.hbm.port.HbmPort;
import com.hbm.port.material.Components;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the hazmat slice: the six items, sixteen suit pieces, their original 1.7.10
 * stats, repair items, radiation coefficients, the ported recipes, the deliberately skipped ones
 * and the creative entries.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class HazmatGameTests {
    private static final String[] ITEM_NAMES = {
            "hazmat_cloth", "hazmat_cloth_red", "hazmat_cloth_grey", "plate_paa", "gas_mask", "gas_mask_filter"};
    private static final String[][] ARMOR_NAMES = {
            {"hazmat_helmet", "hazmat_plate", "hazmat_legs", "hazmat_boots"},
            {"hazmat_helmet_red", "hazmat_plate_red", "hazmat_legs_red", "hazmat_boots_red"},
            {"hazmat_helmet_grey", "hazmat_plate_grey", "hazmat_legs_grey", "hazmat_boots_grey"},
            {"hazmat_paa_helmet", "hazmat_paa_plate", "hazmat_paa_legs", "hazmat_paa_boots"}};
    private static final String[] MATERIAL_KEYS = {"hazmat", "hazmat_red", "hazmat_grey", "paa"};
    private static final String[] REPAIR_NAMES = {"hazmat_cloth", "hazmat_cloth_red", "hazmat_cloth_grey", "plate_paa"};
    private static final int[] DURABILITY_FACTOR = {60, 60, 60, 75};
    private static final int[][] DEFENSE = {{2, 5, 4, 1}, {2, 5, 4, 1}, {2, 5, 4, 1}, {3, 8, 6, 3}};
    private static final int[] ENCHANTMENT = {5, 5, 5, 25};
    private static final double[] FULL_SET_RESISTANCE = {0.6D, 1.0D, 2.0D, 1.7D};
    private static final double[] SLOT_SHARE = {0.2D, 0.4D, 0.3D, 0.1D};
    private static final int[] DURABILITY_TYPE_FACTOR = {11, 16, 15, 13};
    private static final ArmorItem.Type[] TYPES = {
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @GameTest(template = "empty")
    public static void itemsAndArmorRegistration(GameTestHelper helper) {
        for (String name : ITEM_NAMES) {
            Item item = HazmatRegistration.item(name);
            if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)) != item) {
                helper.fail("Missing item " + name);
                return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail("Wrong translation key for " + name + ": " + item.getDescriptionId());
                return;
            }
            int expectedStack = name.equals("gas_mask") || name.equals("gas_mask_filter") ? 1 : 64;
            if (new ItemStack(item).getMaxStackSize() != expectedStack) {
                helper.fail(name + " has stack size " + new ItemStack(item).getMaxStackSize()
                        + " instead of " + expectedStack);
                return;
            }
        }
        Item cloth = HazmatRegistration.item("hazmat_cloth");
        Item redCloth = HazmatRegistration.item("hazmat_cloth_red");
        Item greyCloth = HazmatRegistration.item("hazmat_cloth_grey");
        Item paaPlate = HazmatRegistration.item("plate_paa");
        if (cloth instanceof ArmorItem || redCloth instanceof ArmorItem
                || greyCloth instanceof ArmorItem || paaPlate instanceof ArmorItem) {
            helper.fail("A cloth or PaA plate is not a plain item");
            return;
        }
        if (paaPlate.getRarity(new ItemStack(paaPlate)) != Rarity.UNCOMMON) {
            helper.fail("plate_paa lost its original uncommon rarity");
            return;
        }
        Item filter = HazmatRegistration.item("gas_mask_filter");
        if (new ItemStack(filter).getMaxDamage() != 20000) {
            helper.fail("gas_mask_filter does not carry the original 20000 durability");
            return;
        }
        Item mask = HazmatRegistration.item("gas_mask");
        if (!(mask instanceof ArmorItem gasMask) || gasMask.getType() != ArmorItem.Type.HELMET
                || gasMask.getEquipmentSlot() != EquipmentSlot.HEAD || gasMask.getMaxDamage() != 165) {
            helper.fail("gas_mask does not carry the original iron helmet stats");
            return;
        }

        for (int set = 0; set < ARMOR_NAMES.length; set++) {
            HbmArmorMaterial material = HazmatRegistration.material(MATERIAL_KEYS[set]);
            if (material == null || material.getDurabilityMultiplier() != DURABILITY_FACTOR[set]
                    || material.getEnchantmentValue() != ENCHANTMENT[set]
                    || material.getToughness() != 0F || material.getKnockbackResistance() != 0F) {
                helper.fail("Wrong armor material for " + MATERIAL_KEYS[set]);
                return;
            }
            for (int piece = 0; piece < 4; piece++) {
                String name = ARMOR_NAMES[set][piece];
                Item item = HazmatRegistration.item(name);
                if (!(item instanceof HazmatArmorItem armor) || armor.getType() != TYPES[piece]
                        || armor.getEquipmentSlot() != SLOTS[piece] || new ItemStack(item).getMaxStackSize() != 1) {
                    helper.fail(name + " is not a single-stack armor piece in the right slot");
                    return;
                }
                int durability = DURABILITY_FACTOR[set] * DURABILITY_TYPE_FACTOR[piece];
                if (armor.getMaxDamage() != durability || armor.getDefense() != DEFENSE[set][piece]
                        || armor.getMaterial() != material) {
                    helper.fail(name + " has wrong stats: durability " + armor.getMaxDamage()
                            + ", defense " + armor.getDefense());
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void repairItemsResolve(GameTestHelper helper) {
        for (int set = 0; set < ARMOR_NAMES.length; set++) {
            HbmArmorMaterial material = HazmatRegistration.material(MATERIAL_KEYS[set]);
            Item repairItem = HazmatRegistration.item(REPAIR_NAMES[set]);
            Ingredient repair = material.getRepairIngredient();
            if (repair.isEmpty() || !repair.test(new ItemStack(repairItem))) {
                helper.fail("Repair ingredient does not accept " + REPAIR_NAMES[set]);
                return;
            }
            Item wrong = HazmatRegistration.item(REPAIR_NAMES[(set + 1) % REPAIR_NAMES.length]);
            if (repair.test(new ItemStack(wrong))) {
                helper.fail("Repair ingredient for " + MATERIAL_KEYS[set] + " accepts " + wrong);
                return;
            }
            for (String name : ARMOR_NAMES[set]) {
                ArmorItem armor = (ArmorItem) HazmatRegistration.item(name);
                if (!armor.isValidRepairItem(new ItemStack(armor), new ItemStack(repairItem))
                        || armor.isValidRepairItem(new ItemStack(armor), new ItemStack(wrong))) {
                    helper.fail("Armor repair check is wrong for " + name);
                    return;
                }
            }
        }
        ArmorItem mask = (ArmorItem) HazmatRegistration.item("gas_mask");
        if (mask.getMaterial().getRepairIngredient().isEmpty()
                || !mask.getMaterial().getRepairIngredient().test(new ItemStack(Items.IRON_INGOT))) {
            helper.fail("gas_mask lost its iron repair ingredient");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationResistanceMatchesOriginal(GameTestHelper helper) {
        for (int set = 0; set < ARMOR_NAMES.length; set++) {
            double total = 0D;
            for (int piece = 0; piece < 4; piece++) {
                Item item = HazmatRegistration.item(ARMOR_NAMES[set][piece]);
                double expected = FULL_SET_RESISTANCE[set] * SLOT_SHARE[piece];
                double actual = ((HazmatProtection) item).getRadiationResistance();
                double lookedUp = HazmatRegistration.getRadiationResistance(new ItemStack(item));
                if (Math.abs(actual - expected) > 1E-9 || Math.abs(lookedUp - expected) > 1E-9) {
                    helper.fail(ARMOR_NAMES[set][piece] + " has radiation resistance " + actual
                            + " instead of " + expected);
                    return;
                }
                total += actual;
            }
            if (Math.abs(total - FULL_SET_RESISTANCE[set]) > 1E-9) {
                helper.fail("The " + MATERIAL_KEYS[set] + " set totals " + total
                        + " instead of " + FULL_SET_RESISTANCE[set]);
                return;
            }
        }
        double mask = HazmatRegistration.getRadiationResistance(new ItemStack(HazmatRegistration.item("gas_mask")));
        if (Math.abs(mask - 0.07D) > 1E-9) {
            helper.fail("gas_mask has radiation resistance " + mask + " instead of 0.07");
            return;
        }
        for (String name : new String[]{"hazmat_cloth", "hazmat_cloth_red", "hazmat_cloth_grey",
                "plate_paa", "gas_mask_filter"}) {
            if (HazmatRegistration.getRadiationResistance(new ItemStack(HazmatRegistration.item(name))) != 0D) {
                helper.fail(name + " must not carry radiation resistance");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorRecipes(GameTestHelper helper) {
        String[] helmet6 = {"EEE", "EIE", " P "};
        String[] helmet7 = {"EEE", "IEI", "EFE"};
        String[][] patterns = {helmet6, {"E E", "EEE", "EEE"}, {"EEE", "E E", "E E"}, {"E E", "E E"}};
        Map<Character, ItemStack> helmet6Keys = Map.of(
                'I', new ItemStack(Items.GLASS_PANE), 'P', new ItemStack(Components.PLATE_IRON.get()));
        Map<Character, ItemStack> helmet7Keys = Map.of(
                'I', new ItemStack(Items.GLASS_PANE), 'F', new ItemStack(Components.PLATE_IRON.get()));
        for (int set = 0; set < ARMOR_NAMES.length; set++) {
            ItemStack cloth = new ItemStack(HazmatRegistration.item(REPAIR_NAMES[set]));
            for (int piece = 0; piece < 4; piece++) {
                String name = ARMOR_NAMES[set][piece];
                String[] pattern = piece == 0 && (set == 1 || set == 2) ? helmet7 : patterns[piece];
                Map<Character, ItemStack> keys = piece == 0
                        ? (set == 1 || set == 2 ? helmet7Keys : helmet6Keys) : Map.of();
                Map<Character, ItemStack> bound = new HashMap<>();
                bound.put('E', cloth);
                bound.putAll(keys);
                Map<ItemStack, Integer> counts = new HashMap<>();
                counts.put(cloth, countKey(pattern, 'E'));
                if (pattern == helmet6 || pattern == helmet7) {
                    counts.put(new ItemStack(Items.GLASS_PANE), set == 1 || set == 2 ? 2 : 1);
                    counts.put(new ItemStack(Components.PLATE_IRON.get()), 1);
                }
                if (!checkRecipe(helper, name, pattern, bound, new ItemStack(HazmatRegistration.item(name)),
                        counts, new ItemStack(Items.DIRT))) return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clothMaskAndAssemblyRecipes(GameTestHelper helper) {
        if (!checkRecipe(helper, "hazmat_cloth_red", new String[]{"C", "R", "C"},
                Map.of('C', new ItemStack(HazmatRegistration.item("hazmat_cloth")),
                        'R', new ItemStack(Items.REDSTONE)),
                new ItemStack(HazmatRegistration.item("hazmat_cloth_red")),
                Map.of(new ItemStack(HazmatRegistration.item("hazmat_cloth")), 2,
                        new ItemStack(Items.REDSTONE), 1),
                new ItemStack(Items.DIRT))) return;
        if (!checkRecipe(helper, "gas_mask", new String[]{"PPP", "GPG", " F "},
                Map.of('P', new ItemStack(HbmPort.PLATE_STEEL.get()),
                        'G', new ItemStack(Items.GLASS_PANE),
                        'F', new ItemStack(Components.PLATE_IRON.get())),
                new ItemStack(HazmatRegistration.item("gas_mask")),
                Map.of(new ItemStack(HbmPort.PLATE_STEEL.get()), 4,
                        new ItemStack(Items.GLASS_PANE), 2,
                        new ItemStack(Components.PLATE_IRON.get()), 1),
                new ItemStack(Items.DIRT))) return;

        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "assembly/hazcloth")).orElse(null);
        if (!(recipe instanceof AssemblyRecipe hazcloth)) {
            helper.fail("Missing assembly recipe hazcloth");
            return;
        }
        if (hazcloth.duration() != 50 || hazcloth.power() != 100L
                || hazcloth.pool() != null || hazcloth.group() != null) {
            helper.fail("hazcloth does not carry the original duration/power/pool/group");
            return;
        }
        if (hazcloth.inputCount() != 2 || hazcloth.count(0) != 4 || hazcloth.count(1) != 8) {
            helper.fail("hazcloth does not carry the original input counts");
            return;
        }
        if (!hazcloth.input(0).test(new ItemStack(HbmPort.POWDER_LEAD.get()))
                || !hazcloth.input(1).test(new ItemStack(Items.STRING))) {
            helper.fail("hazcloth inputs do not resolve to lead dust and string");
            return;
        }
        if (!hazcloth.output().is(HazmatRegistration.item("hazmat_cloth")) || hazcloth.output().getCount() != 4) {
            helper.fail("hazcloth does not output four hazmat cloth");
            return;
        }
        SimpleContainer grid = new SimpleContainer(12);
        grid.setItem(0, new ItemStack(HbmPort.POWDER_LEAD.get(), 4));
        grid.setItem(1, new ItemStack(Items.STRING, 8));
        if (!hazcloth.matchesInputs(grid)) {
            helper.fail("hazcloth did not match four lead dust and eight string");
            return;
        }
        grid.setItem(0, new ItemStack(HbmPort.POWDER_LEAD.get(), 3));
        if (hazcloth.matchesInputs(grid)) {
            helper.fail("hazcloth matched with three lead dust");
            return;
        }
        grid.setItem(0, new ItemStack(Items.DIRT, 4));
        if (hazcloth.matchesInputs(grid)) {
            helper.fail("hazcloth matched dirt");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedRecipesAreAbsent(GameTestHelper helper) {
        for (String skipped : new String[]{"hazmat_cloth_grey", "gas_mask_filter", "assembly/filtercoal"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", skipped)).isPresent()) {
                helper.fail("Skipped recipe " + skipped + " was added");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeEntries(GameTestHelper helper) {
        List<Item> creative = HazmatRegistration.creativeItems();
        if (creative.size() != 22 || new HashSet<>(creative).size() != 22) {
            helper.fail("Expected 22 unique creative entries, got " + creative.size());
            return;
        }
        for (String name : ITEM_NAMES) {
            if (!creative.contains(HazmatRegistration.item(name))) {
                helper.fail("Missing creative entry for " + name);
                return;
            }
        }
        for (String[] set : ARMOR_NAMES) {
            for (String name : set) {
                if (!creative.contains(HazmatRegistration.item(name))) {
                    helper.fail("Missing creative entry for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    private static int countKey(String[] pattern, char key) {
        int count = 0;
        for (String row : pattern) {
            for (int i = 0; i < row.length(); i++) if (row.charAt(i) == key) count++;
        }
        return count;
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
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                if (key == ' ') continue;
                grid.setItem(col + row * 3, keys.get(key).copy());
            }
        }
        if (!shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " does not match its own pattern");
            return false;
        }
        ItemStack result = shaped.assemble(grid, helper.getLevel().registryAccess());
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
        grid.setItem(0, wrongItem.copy());
        if (shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " accepted " + wrongItem.getItem());
            return false;
        }
        return true;
    }
}
