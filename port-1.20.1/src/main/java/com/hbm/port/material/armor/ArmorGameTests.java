package com.hbm.port.material.armor;

import com.hbm.port.HbmPort;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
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
 * Game tests for steel, titanium and cobalt armor: registration, slots, the original 1.7.10
 * stats, repair items, recipes and the original armor layer textures.
 *
 * <p>The old {@code ArmorFSB} extras are deliberately absent. For these three sets the original
 * left effects, overlay, step/jump/fall sounds, geiger, VATS, thermal, dash, hard landing,
 * radiation/hazard class and part hiding at their defaults, so there is no configured extra to
 * assert against; {@link HbmArmorItem} documents the omission.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorGameTests {
    private static final String[] MATERIALS = {"steel", "titanium", "cobalt"};
    private static final String[] PIECES = {"helmet", "plate", "legs", "boots"};
    private static final ArmorItem.Type[] TYPES = {
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** 1.7.10 order is helmet, chestplate, leggings, boots. */
    private static final int[] DEFENSE = {3, 8, 6, 3};
    private static final int[][] DURABILITY = {
            {330, 480, 450, 390},
            {275, 400, 375, 325},
            {770, 1120, 1050, 910}};
    private static final int[] DURABILITY_FACTOR = {30, 25, 70};
    private static final int[] ENCHANTMENT = {5, 9, 60};

    @GameTest(template = "empty")
    public static void armorItemsAndSlots(GameTestHelper helper) {
        for (int material = 0; material < MATERIALS.length; material++) {
            for (int piece = 0; piece < PIECES.length; piece++) {
                String name = MATERIALS[material] + "_" + PIECES[piece];
                Item item = ArmorRegistration.item(name);
                if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)) != item) {
                    helper.fail("Missing armor item " + name);
                    return;
                }
                if (!(item instanceof ArmorItem armor)) {
                    helper.fail(name + " is not an ArmorItem");
                    return;
                }
                if (armor.getType() != TYPES[piece] || armor.getEquipmentSlot() != SLOTS[piece]) {
                    helper.fail(name + " is in the wrong armor slot");
                    return;
                }
                if (new ItemStack(item).getMaxStackSize() != 1) {
                    helper.fail(name + " does not stack to one");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorStatsMatchOriginal(GameTestHelper helper) {
        for (int material = 0; material < MATERIALS.length; material++) {
            HbmArmorMaterial armorMaterial = ArmorRegistration.material(MATERIALS[material]);
            if (armorMaterial == null) {
                helper.fail("Missing armor material " + MATERIALS[material]);
                return;
            }
            if (armorMaterial.getDurabilityMultiplier() != DURABILITY_FACTOR[material]
                    || armorMaterial.getEnchantmentValue() != ENCHANTMENT[material]
                    || armorMaterial.getToughness() != 0F || armorMaterial.getKnockbackResistance() != 0F
                    || armorMaterial.getEquipSound() != SoundEvents.ARMOR_EQUIP_IRON) {
                helper.fail("Armor material stats changed for " + MATERIALS[material]);
                return;
            }
            for (int piece = 0; piece < PIECES.length; piece++) {
                String name = MATERIALS[material] + "_" + PIECES[piece];
                ArmorItem armor = (ArmorItem) ArmorRegistration.item(name);
                if (armor.getMaxDamage() != DURABILITY[material][piece]
                        || armor.getDefense() != DEFENSE[piece]
                        || armor.getMaterial() != armorMaterial) {
                    helper.fail("Stats do not match the original for " + name
                            + " (durability " + armor.getMaxDamage() + ", defense " + armor.getDefense() + ")");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorRepairIngredients(GameTestHelper helper) {
        Item[] ingots = {HbmPort.INGOT_STEEL.get(), HbmPort.INGOT_TITANIUM.get(), ingot("ingot_cobalt")};
        for (int material = 0; material < MATERIALS.length; material++) {
            HbmArmorMaterial armorMaterial = ArmorRegistration.material(MATERIALS[material]);
            Ingredient repair = armorMaterial.getRepairIngredient();
            if (repair.isEmpty() || !repair.test(new ItemStack(ingots[material]))) {
                helper.fail("Repair ingredient does not accept " + MATERIALS[material] + " ingot");
                return;
            }
            if (repair.test(new ItemStack(ingots[(material + 1) % ingots.length]))) {
                helper.fail("Repair ingredient accepts the wrong ingot for " + MATERIALS[material]);
                return;
            }
            String helmet = MATERIALS[material] + "_helmet";
            ArmorItem item = (ArmorItem) ArmorRegistration.item(helmet);
            if (!item.isValidRepairItem(new ItemStack(item), new ItemStack(ingots[material]))
                    || item.isValidRepairItem(new ItemStack(item), new ItemStack(ingots[(material + 1) % ingots.length]))) {
                helper.fail("Armor repair check is wrong for " + helmet);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorRecipes(GameTestHelper helper) {
        String[][] simplePatterns = {
                {"III", "I I"},
                {"I I", "III", "III"},
                {"III", "I I", "I I"},
                {"I I", "I I"}};
        int[] simpleCounts = {5, 8, 7, 4};
        String[][] cobaltPatterns = {
                {"ECE"},
                {" E ", "ECE", " E "},
                {"ECE", "E E"},
                {"ECE"}};
        int[] cobaltCounts = {2, 4, 4, 2};
        for (int material = 0; material < MATERIALS.length; material++) {
            Item ingot = material == 0 ? HbmPort.INGOT_STEEL.get()
                    : material == 1 ? HbmPort.INGOT_TITANIUM.get() : ingot("ingot_cobalt");
            for (int piece = 0; piece < PIECES.length; piece++) {
                String name = MATERIALS[material] + "_" + PIECES[piece];
                if (material < 2) {
                    if (!checkRecipe(helper, name, simplePatterns[piece],
                            Map.of('I', new ItemStack(ingot)), new ItemStack(ArmorRegistration.item(name)),
                            Map.of(new ItemStack(ingot), simpleCounts[piece]), new ItemStack(Items.DIAMOND))) return;
                } else {
                    ItemStack billet = new ItemStack(ingot("billet_cobalt"));
                    ItemStack steelPiece = new ItemStack(ArmorRegistration.item("steel_" + PIECES[piece]));
                    if (!checkRecipe(helper, name, cobaltPatterns[piece],
                            Map.of('E', billet, 'C', steelPiece), new ItemStack(ArmorRegistration.item(name)),
                            Map.of(billet, cobaltCounts[piece], steelPiece, 1), new ItemStack(ingot))) return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorCreativeAndLayers(GameTestHelper helper) {
        List<Item> creative = ArmorRegistration.creativeItems();
        if (creative.size() != 12) {
            helper.fail("Expected 12 creative armor entries, got " + creative.size());
            return;
        }
        for (String material : MATERIALS) {
            for (String piece : PIECES) {
                String name = material + "_" + piece;
                Item item = ArmorRegistration.item(name);
                if (!creative.contains(item)) {
                    helper.fail("Missing creative entry for " + name);
                    return;
                }
                String expected = "hbm:textures/armor/" + material + (piece.equals("legs") ? "_2.png" : "_1.png");
                String actual = ((HbmArmorItem) item).getArmorTexture(new ItemStack(item), null,
                        ((ArmorItem) item).getEquipmentSlot(), null);
                if (!expected.equals(actual)) {
                    helper.fail("Wrong armor layer for " + name + " (" + actual + ")");
                    return;
                }
            }
        }
        helper.succeed();
    }

    /** Armor-granted effects keep the original PotionEffect flags: not ambient, particles visible. */
    @GameTest(template = "empty")
    public static void armorEffectsUseTheOriginalPotionEffectFlags(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ArmorAbilities set = ArmorAbilities.builder()
                .addEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 20, 1).build();
        ArmorAbilityHandler.applyAbilities(player, set);
        var effect = player.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST);
        if (effect == null || effect.getDuration() != 20 || effect.getAmplifier() != 1
                || effect.isAmbient() || !effect.isVisible()) {
            helper.fail("Armor effect flags changed: " + effect);
            return;
        }
        helper.succeed();
    }

    /**
     * Checks the shaped pattern, the assembled result and the exact number of each counted
     * ingredient. The wrong-item placement then proves the recipe does not accept a substitute.
     */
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
                ItemStack ingredient = keys.get(key);
                if (ingredient == null) {
                    helper.fail("Unbound pattern key " + key + " in " + name);
                    return false;
                }
                grid.setItem(col + row * 3, ingredient.copy());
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

    private static Item ingot(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name));
    }
}
