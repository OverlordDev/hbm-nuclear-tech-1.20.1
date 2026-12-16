package com.hbm.port.item.loot2;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.armor.DamageResistanceHandler;
import com.hbm.port.block.crate.CrateLoot;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.item.kits.KitCustomItem;
import com.hbm.port.item.kits.KitRegistration;
import com.hbm.port.item.kits.MagicBookRecipes;
import com.hbm.port.item.ItemStamp.StampType;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorAbilityHandler;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.missile.assembly.ItemCustomMissilePart;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartType;
import com.hbm.port.missile.assembly.MissileParts;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.EnumAmmo;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemAmmo;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunStandard;
import com.hbm.port.world.loot.LootGenerator;
import com.hbm.port.world.loot.LootPool;
import com.hbm.port.world.loot.LootPoolsPile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Loot2GameTests {
    private static final Logger LOGGER = LogManager.getLogger("loot2-tests");
    private static final float EPS = 1.0E-4F;
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private static Item item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", path));
        return item == null ? Items.AIR : item;
    }

    private static ItemStack stack(String path) {
        Item item = item(path);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static List<String> tooltip(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        for (Component line : stack.getTooltipLines(null, TooltipFlag.Default.NORMAL)) lines.add(line.getString());
        return lines;
    }

    private static double attackDamage(Item item) {
        double total = 0D;
        for (AttributeModifier modifier : item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(Attributes.ATTACK_DAMAGE)) total += modifier.getAmount();
        return total;
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static int count(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) total += stack.getCount();
        return total;
    }

    private static void putInHand(Player player, ItemStack stack) {
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, stack);
    }

    private static boolean startsUse(Item item, Player player) {
        return item.use(player.level(), player, InteractionHand.MAIN_HAND).getResult().consumesAction();
    }

    private static boolean resolves(LootPool.Entry entry) {
        if (entry.custom() != null) return !entry.custom().get().isEmpty();
        if (entry.itemId() == null) return false;
        Item found = ForgeRegistries.ITEMS.getValue(new ResourceLocation(entry.itemId()));
        return found != null && found != Items.AIR;
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void itemsRegisteredWithOriginalIdsAndStats(GameTestHelper helper) {
        String[] ids = {"bottle_nuka", "bottle_quantum", "bottle_sparkle", "bottle_rad", "bottle_opener",
                "canteen_vodka", "siox", "canned_bhole", "canned_fist", "canned_recursion", "wrench",
                "matchstick", "gun_kit_1", "gun_kit_2", "ingot_chainsteel", "mysteryshovel",
                "ammo_container", "ammo_container_alt", "casing_small", "casing_large", "casing_small_steel",
                "casing_large_steel", "casing_shotshell", "casing_buckshot", "casing_buckshot_advanced",
                "ammo_g40_he", "loot_10", "loot_15", "loot_misc", "stamp_357", "stamp_44", "stamp_9",
                "stamp_50", "stamp_desh_357", "stamp_desh_44", "stamp_desh_9", "stamp_desh_50",
                "taurun_helmet", "taurun_plate", "taurun_legs", "taurun_boots", "can_smart", "can_creature",
                "can_redbomb", "can_mrsugar", "can_overcharge", "can_luna", "can_bepis", "can_breen"};
        if (Loot2Registration.ids().size() != ids.length) {
            helper.fail("Loot2 registered " + Loot2Registration.ids().size() + " ids instead of " + ids.length); return;
        }
        for (String id : ids) {
            Item item = Loot2Registration.item(id);
            if (item == null || item == Items.AIR || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id)) != item) {
                helper.fail("hbm:" + id + " is not registered under its original id"); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + id)) {
                helper.fail("hbm:" + id + " has translation key " + item.getDescriptionId()); return;
            }
        }
        for (String id : new String[]{"bottle_nuka", "bottle_quantum", "bottle_sparkle", "bottle_rad",
                "can_smart", "can_creature", "can_redbomb", "can_mrsugar", "can_overcharge", "can_luna",
                "can_bepis", "can_breen"}) {
            ItemStack drink = stack(id);
            if (!(drink.getItem() instanceof DrinkItem) || drink.getMaxStackSize() != 64
                    || drink.getItem().getUseDuration(drink) != 32
                    || drink.getItem().getUseAnimation(drink) != UseAnim.DRINK) {
                helper.fail("hbm:" + id + " lost its 64-stack/32-tick drink values"); return;
            }
        }
        if (new ItemStack(item("wrench")).getMaxStackSize() != 1 || item("wrench").getMaxDamage() != 750
                || Math.abs(attackDamage(item("wrench")) - 5.0D) > 1.0E-6D
                || !(item("wrench") instanceof WrenchItem)) {
            helper.fail("wrench lost its steel sword material (750 uses, total damage 6)"); return;
        }
        if (new ItemStack(item("bottle_opener")).getMaxStackSize() != 1
                || item("bottle_opener").getMaxDamage() != 250
                || Math.abs(attackDamage(item("bottle_opener")) - 3.5D) > 1.0E-6D) {
            helper.fail("bottle_opener lost its OPENER material (250 uses, total damage 4.5)"); return;
        }
        if (item("gun_kit_1").getMaxDamage() != 9 || item("gun_kit_2").getMaxDamage() != 99
                || new ItemStack(item("gun_kit_1")).getMaxStackSize() != 1
                || new ItemStack(item("gun_kit_2")).getMaxStackSize() != 1) {
            helper.fail("gun kit max damage is not the original dura - 1 (9 / 99)"); return;
        }
        if (item("canteen_vodka").getMaxDamage() != 180 || new ItemStack(item("canteen_vodka")).getMaxStackSize() != 1) {
            helper.fail("canteen_vodka lost its 180-tick cooldown durability"); return;
        }
        if (!(item("ammo_container") instanceof AmmoContainerItem normal) || normal.makeshift()
                || !(item("ammo_container_alt") instanceof AmmoContainerItem alt) || !alt.makeshift()
                || new ItemStack(item("ammo_container")).getMaxStackSize() != 1
                || new ItemStack(item("ammo_container_alt")).getMaxStackSize() != 1) {
            helper.fail("ammo_container meta flattening is wrong"); return;
        }
        if (!(item("ingot_chainsteel") instanceof HotItem hot) || hot.maxHeat() != 100
                || new ItemStack(item("ingot_chainsteel")).getMaxStackSize() != 64) {
            helper.fail("ingot_chainsteel is not ItemHot(100) / stack 64"); return;
        }
        if (!(item("mysteryshovel") instanceof MysteryShovelItem)
                || new ItemStack(item("mysteryshovel")).getMaxStackSize() != 1) {
            helper.fail("mysteryshovel lost its stack-1 ItemMS values"); return;
        }
        if (item("ammo_g40_he") instanceof ItemAmmo ammo && ammo.getAmmoType() == EnumAmmo.G40_HE
                && new ItemStack(ammo).getMaxStackSize() == 64
                && EnumAmmo.values().length == 110 && EnumAmmo.G40_HE.itemId().equals("ammo_g40_he")) {
            // correct
        } else {
            helper.fail("ammo_g40_he is not the appended EnumAmmo.G40_HE / stack-64 item"); return;
        }
        for (String id : new String[]{"casing_small", "casing_large", "casing_small_steel", "casing_large_steel",
                "casing_shotshell", "casing_buckshot", "casing_buckshot_advanced"}) {
            if (new ItemStack(item(id)).getMaxStackSize() != 64) {
                helper.fail("hbm:" + id + " is not stack 64"); return;
            }
        }
        Object[][] stamps = {{"stamp_357", StampType.C357, 1000}, {"stamp_44", StampType.C44, 1000},
                {"stamp_9", StampType.C9, 1000}, {"stamp_50", StampType.C50, 1000},
                {"stamp_desh_357", StampType.C357, 0}, {"stamp_desh_44", StampType.C44, 0},
                {"stamp_desh_9", StampType.C9, 0}, {"stamp_desh_50", StampType.C50, 0}};
        for (Object[] row : stamps) {
            Item stamp = item((String) row[0]);
            if (!(stamp instanceof ItemStamp itemStamp) || itemStamp.stampType() != row[1]
                    || stamp.getMaxDamage() != (int) row[2] || new ItemStack(stamp).getMaxStackSize() != 1) {
                helper.fail(row[0] + " lost its original stamp type or durability"); return;
            }
        }
        Object[][] foods = {{"canned_bhole", 10, 1.0F}, {"canned_fist", 6, 0.75F}, {"canned_recursion", 1, 1.0F}};
        for (Object[] row : foods) {
            FoodProperties food = item((String) row[0]).getFoodProperties();
            if (food == null || food.getNutrition() != (int) row[1]
                    || Math.abs(food.getSaturationModifier() - (float) row[2]) > EPS
                    || food.canAlwaysEat() || new ItemStack(item((String) row[0])).getMaxStackSize() != 64) {
                helper.fail(row[0] + " lost its ItemConserve nutrition/saturation"); return;
            }
        }
        if (!(item("siox") instanceof SioxItem) || item("siox").getFoodProperties() != null
                || new ItemStack(item("siox")).getMaxStackSize() != 64) {
            helper.fail("siox is not the stack-64 always-edible ItemPill item"); return;
        }
        for (String id : new String[]{"loot_10", "loot_15", "loot_misc"}) {
            if (!(item(id) instanceof LootCrateItem) || new ItemStack(item(id)).getMaxStackSize() != 1) {
                helper.fail(id + " is not a stack-1 loot crate"); return;
            }
        }
        if (tooltip(stack("mysteryshovel")).stream().noneMatch(line -> line.equals("Lost but not forgotten"))
                || tooltip(stack("bottle_opener")).stream().noneMatch(line -> line.equals("My very own bottle opener."))
                || tooltip(stack("bottle_nuka")).stream().noneMatch(line -> line.equals("[Requires bottle opener]"))
                || tooltip(stack("bottle_nuka")).stream().noneMatch(line -> line.equals("Contains about 210 kcal and 1500 mSv."))
                || tooltip(stack("wrench")).stream().noneMatch(line -> line.equals("Right-click anchor to connect"))) {
            helper.fail("A new item lost its original tooltip line"); return;
        }
        ItemStack hotStack = stack("ingot_chainsteel");
        HotItem.heatUp(hotStack);
        if (Math.abs(HotItem.getHeat(hotStack) - 1.0D) > 1.0E-6D || HotItem.getMaxHeat(hotStack) != 100
                || hotStack.getTag().getInt("heat") != 100) {
            helper.fail("HotItem.heatUp did not set heat to 100"); return;
        }
        Player player = helper.makeMockSurvivalPlayer();
        for (int i = 0; i < 3; i++) hotStack.getItem().inventoryTick(hotStack, helper.getLevel(), player, 0, false);
        if (hotStack.getTag().getInt("heat") != 97) { helper.fail("HotItem inventory tick did not cool by 3"); return; }
        hotStack.getTag().putInt("heat", 0);
        hotStack.getItem().inventoryTick(hotStack, helper.getLevel(), player, 0, false);
        if (hotStack.hasTag()) { helper.fail("HotItem did not clear its tag at heat 0"); return; }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void assetsModelsAndLangFragments(GameTestHelper helper) {
        Path root = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
        for (String id : Loot2Registration.ids()) {
            String originalName = id;
            String file = id + ".png";
            String layer = id;
            if (id.equals("mysteryshovel")) {
                originalName = "cursed_shovel"; file = "cursed_shovel.png"; layer = "cursed_shovel";
            } else if (id.equals("ammo_g40_he")) {
                originalName = "ammo_standard.g40_he"; file = "ammo_g40_he.png"; layer = "ammo_g40_he";
            } else if (id.startsWith("casing_")) {
                originalName = "casing." + id.substring("casing_".length());
            } else if (id.equals("stamp_desh_357")) {
                originalName = "stamp_357_desh"; file = originalName + ".png"; layer = originalName;
            } else if (id.equals("stamp_desh_44")) {
                originalName = "stamp_44_desh"; file = originalName + ".png"; layer = originalName;
            } else if (id.equals("stamp_desh_9")) {
                originalName = "stamp_9_desh"; file = originalName + ".png"; layer = originalName;
            } else if (id.equals("stamp_desh_50")) {
                originalName = "stamp_50_desh"; file = originalName + ".png"; layer = originalName;
            }
            Path original = root.resolve("../src/main/resources/assets/hbm/textures/items/" + originalName + ".png");
            Path copied = root.resolve("src/main/resources/assets/hbm/textures/item/" + file);
            try {
                if (!Files.exists(original) || !Files.exists(copied)
                        || !java.util.Arrays.equals(Files.readAllBytes(original), Files.readAllBytes(copied))) {
                    helper.fail("Texture for " + id + " (" + file + ") is missing or not byte-identical to " + originalName + ".png");
                    return;
                }
            } catch (IOException e) {
                helper.fail("Texture read failed for " + id); return;
            }
            String model = readResource("/assets/hbm/models/item/" + id + ".json");
            if (!model.contains("\"hbm:item/" + layer + "\"")) {
                helper.fail("Model for " + id + " does not reference hbm:item/" + layer + ": " + model); return;
            }
            byte[] header = readHeader("/assets/hbm/textures/item/" + file);
            if (header == null || !java.util.Arrays.equals(header, PNG_SIGNATURE)) {
                helper.fail("Texture " + file + " is not a PNG"); return;
            }
        }
        for (String layer : new String[]{"starmetal_1.png", "starmetal_2.png"}) {
            try {
                Path original = root.resolve("../src/main/resources/assets/hbm/textures/armor/" + layer);
                Path copied = root.resolve("src/main/resources/assets/hbm/textures/armor/" + layer);
                if (!java.util.Arrays.equals(Files.readAllBytes(original), Files.readAllBytes(copied))) {
                    helper.fail("Armor layer " + layer + " is not byte-identical"); return;
                }
            } catch (IOException e) { helper.fail("Armor layer read failed: " + layer); return; }
        }
        for (String extra : new String[]{"ingot_chainsteel_hot.png"}) {
            try {
                Path original = root.resolve("../src/main/resources/assets/hbm/textures/items/" + extra);
                Path copied = root.resolve("src/main/resources/assets/hbm/textures/item/" + extra);
                if (!java.util.Arrays.equals(Files.readAllBytes(original), Files.readAllBytes(copied))) {
                    helper.fail("Texture " + extra + " is not byte-identical"); return;
                }
            } catch (IOException e) { helper.fail("Texture read failed: " + extra); return; }
        }
        // Lang fragments: all new keys in every locale; the merged language files carry the same values.
        Set<String> expectedKeys = new HashSet<>();
        for (String id : Loot2Registration.ids()) expectedKeys.add("item.hbm." + id);
        expectedKeys.add("item.hbm.siox.desc");
        expectedKeys.add("item.hbm.ammo_container.desc");
        expectedKeys.add("item.hbm.ammo_container_alt.desc");
        expectedKeys.add("item.hbm.canned_bhole.desc");
        expectedKeys.add("item.hbm.canned_fist.desc");
        expectedKeys.add("item.hbm.canned_recursion.desc");
        expectedKeys.add("item.ammo_standard.g40_he.name");
        for (String code : new String[]{"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru",
                "uk_ua", "zh_cn"}) {
            Path fragment = root.resolve("merge/loot2/lang_" + code + ".json");
            if (!Files.isRegularFile(fragment)) { helper.fail("Missing merge/loot2/lang_" + code + ".json"); return; }
            try {
                JsonObject json = JsonParser.parseString(Files.readString(fragment, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject merged = JsonParser.parseString(readResource("/assets/hbm/lang/" + code + ".json")).getAsJsonObject();
                for (String key : expectedKeys) {
                    if (!json.has(key) || json.get(key).getAsString().isEmpty()) {
                        helper.fail("Lang " + code + " is missing " + key); return;
                    }
                    if (!merged.has(key) || !merged.get(key).getAsString().equals(json.get(key).getAsString())) {
                        helper.fail("Lang " + code + " fragment differs from merged " + key); return;
                    }
                }
                for (String key : json.keySet()) {
                    if (!expectedKeys.contains(key)) { helper.fail("Lang " + code + " has unexpected key " + key); return; }
                }
                if (code.equals("en_us")) {
                    String alt = json.get("item.hbm.ammo_container_alt.desc").getAsString();
                    String normal = json.get("item.hbm.ammo_container.desc").getAsString();
                    if (!normal.contains("up to three held weapons")
                            || !alt.contains("up to three held weapons")
                            || !alt.contains("$") || !alt.contains("Does not include mini nukes")
                            || !json.get("item.hbm.siox.desc").getAsString().contains("Reverses mesothelioma")
                            || !json.get("item.hbm.canned_bhole.desc").getAsString().contains("singularities")
                            || !json.get("item.hbm.canned_fist.desc").getAsString().equalsIgnoreCase("ow")
                            || !json.get("item.hbm.canned_recursion.desc").getAsString().contains("Canned Recursion")) {
                        helper.fail("en_us loot2 description strings changed"); return;
                    }
                }
            } catch (Exception e) { helper.fail("Lang fragment parse failed for " + code); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void drinksConsumablesAndCanteenBehave(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        putInHand(player, new ItemStack(item("bottle_nuka")));
        player.setHealth(10F);
        if (startsUse(item("bottle_nuka"), player)) {
            helper.fail("bottle_nuka was usable without a bottle opener"); return;
        }
        give(player, new ItemStack(item("bottle_opener")));
        ItemStack bottle = player.getMainHandItem();
        if (!startsUse(item("bottle_nuka"), player) || !player.isUsingItem()) {
            helper.fail("bottle_nuka did not start drinking with an opener"); return;
        }
        ItemStack result = bottle.finishUsingItem(player.level(), player);
        if (!result.is(item("bottle_empty")) || result.getCount() != 1
                || count(player, item("cap_nuka")) != 1 || !bottle.isEmpty()) {
            helper.fail("bottle_nuka did not return bottle_empty + cap_nuka: " + result + " / caps=" + count(player, item("cap_nuka")));
            return;
        }
        if (Math.abs(player.getHealth() - 14F) > EPS
                || !hasEffect(player, MobEffects.MOVEMENT_SPEED, 600, 1)
                || !hasEffect(player, MobEffects.DIG_SPEED, 600, 1)) {
            helper.fail("bottle_nuka effects/heal changed: hp=" + player.getHealth()); return;
        }
        if (Math.abs(EntityRadiation.getRadiation(player) - 5F) > EPS) {
            helper.fail("bottle_nuka radiation is " + EntityRadiation.getRadiation(player) + " instead of 5"); return;
        }
        Player miner = helper.makeMockSurvivalPlayer();
        putInHand(miner, new ItemStack(item("bottle_quantum")));
        give(miner, new ItemStack(item("bottle_opener")));
        ItemStack quantum = miner.getMainHandItem();
        miner.setHealth(8F);
        quantum.finishUsingItem(miner.level(), miner);
        if (!quantum.isEmpty() || Math.abs(miner.getHealth() - 18F) > EPS
                || !hasEffect(miner, MobEffects.MOVEMENT_SPEED, 600, 1)
                || !hasEffect(miner, MobEffects.DAMAGE_RESISTANCE, 600, 2)
                || !hasEffect(miner, MobEffects.DAMAGE_BOOST, 600, 1)
                || Math.abs(EntityRadiation.getRadiation(miner) - 15F) > EPS) {
            helper.fail("bottle_quantum effects changed"); return;
        }
        // Two-stack drink adds the container to the inventory instead of replacing the hand.
        Player bulk = helper.makeMockSurvivalPlayer();
        ItemStack cans = new ItemStack(item("can_smart"), 2);
        putInHand(bulk, cans);
        ItemStack after = cans.finishUsingItem(bulk.level(), bulk);
        if (!after.is(item("can_smart")) || after.getCount() != 1
                || count(bulk, item("can_empty")) != 1 || count(bulk, item("ring_pull")) != 1) {
            helper.fail("can_smart two-stack container/cap handling changed"); return;
        }
        if (!hasEffect(bulk, MobEffects.DAMAGE_RESISTANCE, 600, 2)
                || !hasEffect(bulk, MobEffects.DAMAGE_BOOST, 600, 0)) {
            helper.fail("can_smart effects changed"); return;
        }
        // Cans need no opener and cover the remaining effect sets.
        Object[][] canEffects = {
                {"can_creature", MobEffects.REGENERATION, 600, 1},
                {"can_redbomb", MobEffects.ABSORPTION, 600, 2},
                {"can_mrsugar", MobEffects.JUMP, 600, 2},
                {"can_overcharge", MobEffects.DAMAGE_BOOST, 600, 0},
                {"can_luna", MobEffects.REGENERATION, 600, 2},
                {"can_bepis", MobEffects.MOVEMENT_SPEED, 600, 3},
                {"can_breen", MobEffects.CONFUSION, 600, 0}};
        for (Object[] row : canEffects) {
            Player drinker = helper.makeMockSurvivalPlayer();
            putInHand(drinker, new ItemStack(item((String) row[0])));
            ItemStack can = drinker.getMainHandItem();
            if (!startsUse(item((String) row[0]), drinker)) {
                helper.fail(row[0] + " could not be opened"); return;
            }
            ItemStack canResult = can.finishUsingItem(drinker.level(), drinker);
            if (!can.isEmpty() || !canResult.is(item("can_empty")) || canResult.getCount() != 1
                    || !hasEffect(drinker, (net.minecraft.world.effect.MobEffect) row[1], (int) row[2], (int) row[3])
                    || count(drinker, item("can_empty")) != 0) {
                helper.fail(row[0] + " effect or container changed"); return;
            }
            drinker.discard();
        }
        // Siox is an always-edible 10-tick pill.
        Player patient = helper.makeMockSurvivalPlayer();
        patient.getFoodData().setFoodLevel(20);
        ItemStack siox = new ItemStack(item("siox"));
        putInHand(patient, siox);
        if (!startsUse(item("siox"), patient) || item("siox").getUseDuration(siox) != 10) {
            helper.fail("siox is not usable while full or lost its 10 tick use"); return;
        }
        siox.finishUsingItem(patient.level(), patient);
        if (!siox.isEmpty()) { helper.fail("siox was not consumed"); return; }
        // Canteen: full cooldown then drink and recover one point per second.
        Player sipper = helper.makeMockSurvivalPlayer();
        ItemStack canteen = new ItemStack(item("canteen_vodka"));
        putInHand(sipper, canteen);
        if (canteen.getDamageValue() != 0 || !startsUse(item("canteen_vodka"), sipper)
                || item("canteen_vodka").getUseDuration(canteen) != 10) {
            helper.fail("canteen_vodka did not start from damage 0 with a 10 tick drink"); return;
        }
        canteen.finishUsingItem(sipper.level(), sipper);
        if (canteen.getDamageValue() != 180
                || !hasEffect(sipper, MobEffects.CONFUSION, 200, 0)
                || !hasEffect(sipper, MobEffects.DAMAGE_BOOST, 600, 2)) {
            helper.fail("canteen_vodka cooldown or effects changed: damage=" + canteen.getDamageValue()); return;
        }
        if (startsUse(item("canteen_vodka"), sipper)) {
            helper.fail("canteen_vodka was drinkable while cooling down"); return;
        }
        sipper.tickCount = 20;
        canteen.setDamageValue(5);
        item("canteen_vodka").inventoryTick(canteen, sipper.level(), sipper, 0, false);
        if (canteen.getDamageValue() != 4) { helper.fail("canteen_vodka cooldown did not tick"); return; }
        // Special conserves: can_key + FIST damage / RECURSION duplication / BHOLE food.
        Player eater = helper.makeMockSurvivalPlayer();
        eater.getFoodData().setFoodLevel(10);
        ItemStack fist = new ItemStack(item("canned_fist"), 2);
        putInHand(eater, fist);
        item("canned_fist").use(eater.level(), eater, InteractionHand.MAIN_HAND);
        fist.finishUsingItem(eater.level(), eater);
        if (fist.getCount() != 1 || eater.getFoodData().getFoodLevel() != 16
                || count(eater, item("can_key")) != 1 || Math.abs(eater.getHealth() - 18F) > EPS) {
            helper.fail("canned_fist eat/key/damage changed: food=" + eater.getFoodData().getFoodLevel()
                    + " hp=" + eater.getHealth()); return;
        }
        Player bholer = helper.makeMockSurvivalPlayer();
        bholer.getFoodData().setFoodLevel(10);
        ItemStack bhole = new ItemStack(item("canned_bhole"));
        putInHand(bholer, bhole);
        item("canned_bhole").use(bholer.level(), bholer, InteractionHand.MAIN_HAND);
        bhole.finishUsingItem(bholer.level(), bholer);
        if (!bhole.isEmpty() || bholer.getFoodData().getFoodLevel() != 20
                || count(bholer, item("can_key")) != 1) {
            helper.fail("canned_bhole food/key changed"); return;
        }
        int kept = 0;
        int seenDup = 0;
        helper.getLevel().random.setSeed(424242L);
        for (int i = 0; i < 60; i++) {
            Player r = helper.makeMockSurvivalPlayer();
            r.getFoodData().setFoodLevel(10);
            ItemStack can = new ItemStack(item("canned_recursion"));
            putInHand(r, can);
            item("canned_recursion").use(r.level(), r, InteractionHand.MAIN_HAND);
            can.finishUsingItem(r.level(), r);
            int newOnes = count(r, item("canned_recursion"));
            if (newOnes == 0) kept++;
            if (newOnes == 1) seenDup++;
            if (count(r, item("can_key")) != 1) { helper.fail("canned_recursion lost can_key"); return; }
            r.discard();
        }
        if (kept == 0 || seenDup == 0) {
            helper.fail("canned_recursion 9-in-10 duplication did not show both outcomes: " + kept + "/" + seenDup); return;
        }
        player.discard();
        miner.discard();
        bulk.discard();
        patient.discard();
        sipper.discard();
        eater.discard();
        bholer.discard();
        helper.succeed();
    }

    private static boolean hasEffect(Player player, net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        MobEffectInstance instance = player.getEffect(effect);
        return instance != null && instance.getDuration() == duration && instance.getAmplifier() == amplifier;
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void taurunArmorValuesAbilitiesAndResistance(GameTestHelper helper) {
        DamageResistanceHandler.initDefaults();
        Object[][] pieces = {{"taurun_helmet", ArmorItem.Type.HELMET, "starmetal_1"},
                {"taurun_plate", ArmorItem.Type.CHESTPLATE, "starmetal_1"},
                {"taurun_legs", ArmorItem.Type.LEGGINGS, "starmetal_2"},
                {"taurun_boots", ArmorItem.Type.BOOTS, "starmetal_1"}};
        Map<ArmorItem.Type, Integer> defense = Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8,
                ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3);
        for (Object[] row : pieces) {
            Item piece = item((String) row[0]);
            if (!(piece instanceof TaurunArmorItem armor) || armor.getType() != row[1]
                    || armor.getMaterial() != Loot2Registration.TAURUN_MATERIAL
                    || new ItemStack(piece).getMaxStackSize() != 1 || armor.isDamageable(new ItemStack(armor))
                    || !armor.getArmorTexture(new ItemStack(armor), null, armor.getEquipmentSlot(), null)
                            .equals("hbm:textures/armor/" + row[2] + ".png")) {
                helper.fail(row[0] + " lost its Taurun type/material/texture or became damageable"); return;
            }
        }
        if (Loot2Registration.TAURUN_MATERIAL.getDurabilityMultiplier() != 150
                || Loot2Registration.TAURUN_MATERIAL.getEnchantmentValue() != 10
                || Loot2Registration.TAURUN_MATERIAL.getToughness() != 0F
                || Loot2Registration.TAURUN_MATERIAL.getKnockbackResistance() != 0F
                || !Loot2Registration.TAURUN_MATERIAL.getRepairIngredient().test(new ItemStack(item("plate_iron")))) {
            helper.fail("Taurun armor material values changed"); return;
        }
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            if (Loot2Registration.TAURUN_MATERIAL.getDefenseForType(type) != defense.get(type)) {
                helper.fail("Taurun defense for " + type + " changed"); return;
            }
        }
        ArmorAbilities abilities = Loot2Registration.TAURUN_ABILITIES;
        if (abilities.effects().size() != 1 || abilities.effects().get(0).effect() != MobEffects.DAMAGE_BOOST
                || abilities.effects().get(0).duration() != 20 || abilities.effects().get(0).amplifier() != 0
                || abilities.stepSize() != 1 || Math.abs(abilities.radiationResistance() - 0.125D) > 1.0E-9D
                || abilities.hazardClasses().size() != 8) {
            helper.fail("Taurun ArmorFSB abilities changed"); return;
        }
        if (((HbmArmorItem) item("taurun_plate")).getAbilities() != abilities
                || ((HbmArmorItem) item("taurun_boots")).getAbilities() != abilities) {
            helper.fail("Taurun pieces do not share the cloned helmet abilities"); return;
        }
        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, stack("taurun_helmet"));
        player.setItemSlot(EquipmentSlot.CHEST, stack("taurun_plate"));
        player.setItemSlot(EquipmentSlot.LEGS, stack("taurun_legs"));
        player.setItemSlot(EquipmentSlot.FEET, stack("taurun_boots"));
        if (ArmorAbilities.wornSet(player) != abilities) { helper.fail("Worn Taurun set not recognized"); return; }
        ArmorAbilityHandler.applyAbilities(player);
        if (!hasEffect(player, MobEffects.DAMAGE_BOOST, 20, 0)) {
            helper.fail("Taurun full set did not apply Strength I for 20 ticks"); return;
        }
        float physical = DamageResistanceHandler.calculateDamage(player, player.level().damageSources().mobAttack(player), 20F, 0F, 0F);
        float fire = DamageResistanceHandler.calculateDamage(player, player.level().damageSources().inFire(), 20F, 0F, 0F);
        float fall = DamageResistanceHandler.calculateDamage(player, player.level().damageSources().fall(), 20F, 0F, 0F);
        if (Math.abs(physical - 15.3F) > EPS || Math.abs(fire - 15.0F) > EPS || Math.abs(fall - 8.0F) > EPS) {
            helper.fail("Taurun resistance stats wrong: phys=" + physical + " fire=" + fire + " fall=" + fall); return;
        }
        List<Component> lines = new ArrayList<>();
        DamageResistanceHandler.addInfo(stack("taurun_plate"), lines);
        if (lines.stream().noneMatch(line -> line.getString().contains("2.0/15%"))
                || lines.stream().noneMatch(line -> line.getString().contains("4.0/50%"))) {
            helper.fail("Taurun set resistance tooltip lines missing: " + lines); return;
        }
        player.discard();
        helper.succeed();
    }

    private record Grid(String recipe, String result, int count, String... slots) { }

    @GameTest(template = "empty", batch = "loot2")
    public static void craftingRecipesMatchOriginal(GameTestHelper helper) {
        List<Grid> recipes = List.of(
                new Grid("wrench", "wrench", 1, "", "ingot_steel", "", "", "minecraft:iron_ingot", "ingot_steel",
                        "minecraft:iron_ingot", "", ""),
                new Grid("canteen_vodka", "canteen_vodka", 1, "minecraft:potato", "", "", "plate_steel", "", "", "", "", ""),
                new Grid("siox", "siox", 8, "powder_coal", "powder_asbestos", "nugget_bismuth", "", "", "", "", "", ""),
                new Grid("ammo_container_alt", "ammo_container_alt", 1, "nitra", "nitra", "", "nitra", "nitra", "", "", "", ""),
                new Grid("bottle_nuka", "bottle_nuka", 1, "bottle_empty", "minecraft:potion", "minecraft:sugar", "powder_coal", "", "", "", "", ""),
                new Grid("bottle_quantum", "bottle_quantum", 1, "bottle_empty", "minecraft:potion", "minecraft:sugar", "trinitite", "", "", "", "", ""),
                new Grid("bottle_sparkle", "bottle_sparkle", 1, "bottle_nuka", "minecraft:carrot", "minecraft:gold_nugget", "", "", "", "", "", ""),
                new Grid("bottle_rad", "bottle_rad", 1, "bottle_quantum", "minecraft:carrot", "minecraft:gold_nugget", "", "", "", "", "", ""),
                new Grid("bottle_opener", "bottle_opener", 1, "plate_steel", "", "", "minecraft:oak_planks", "", "", "", "", ""),
                new Grid("matchstick", "matchstick", 16, "sulfur", "", "", "minecraft:stick", "", "", "", "", ""),
                new Grid("matchstick_from_red_phosphorus", "matchstick", 24, "powder_fire", "", "", "minecraft:stick", "", "", "", "", ""),
                new Grid("casing_shotshell", "casing_shotshell", 2, "plate_gunmetal", "", "", "casing_large", "", "", "", "", ""),
                new Grid("casing_buckshot", "casing_buckshot", 2, "ingot_polymer", "", "", "casing_large", "", "", "", "", ""),
                new Grid("casing_buckshot_advanced", "casing_buckshot_advanced", 2, "ingot_bakelite", "", "", "casing_large_steel", "", "", "", "", ""),
                new Grid("can_smart", "can_smart", 1, "can_empty", "minecraft:potion", "minecraft:sugar", "niter", "", "", "", "", ""),
                new Grid("can_redbomb", "can_redbomb", 1, "can_empty", "minecraft:potion", "minecraft:sugar", "pellet_cluster", "", "", "", "", ""),
                new Grid("can_mrsugar", "can_mrsugar", 1, "can_empty", "minecraft:potion", "minecraft:sugar", "fluorite", "", "", "", "", ""),
                new Grid("can_overcharge", "can_overcharge", 1, "can_empty", "minecraft:potion", "minecraft:sugar", "sulfur", "", "", "", "", ""),
                new Grid("can_luna", "can_luna", 1, "can_empty", "minecraft:potion", "minecraft:sugar", "powder_meteorite_tiny", "", "", "", "", ""));
        for (Grid grid : recipes) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", grid.recipe())).orElse(null);
            if (!(recipe instanceof CraftingRecipe crafting)) {
                helper.fail("Missing crafting recipe hbm:" + grid.recipe()); return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.is(item(grid.result())) || result.getCount() != grid.count()) {
                helper.fail("hbm:" + grid.recipe() + " result " + result + " is not " + grid.count() + " x " + grid.result());
                return;
            }
            TransientCraftingContainer container = grid();
            for (int i = 0; i < grid.slots().length; i++) {
                String slot = grid.slots()[i];
                if (slot.isEmpty()) continue;
                ItemStack ingredient = itemFor(slot);
                if (ingredient.isEmpty()) { helper.fail("Unknown test ingredient " + slot); return; }
                container.setItem(i, ingredient);
            }
            if (!crafting.matches(container, helper.getLevel())) {
                helper.fail("hbm:" + grid.recipe() + " does not match its original ingredients"); return;
            }
        }
        // The press C9/C50 casing recipes are now reachable through the new ammo stamps.
        Object[][] press = {
                {"plate_gunmetal", "stamp_9", "casing_small", 4},
                {"plate_gunmetal", "stamp_50", "casing_large", 2},
                {"plate_weaponsteel", "stamp_9", "casing_small_steel", 4},
                {"plate_weaponsteel", "stamp_50", "casing_large_steel", 2},
                {"plate_gunmetal", "stamp_desh_9", "casing_small", 4},
                {"plate_weaponsteel", "stamp_desh_50", "casing_large_steel", 2}};
        for (Object[] row : press) {
            ItemStack output = PressRecipes.getOutput(new ItemStack(item((String) row[0])),
                    new ItemStack(item((String) row[1])));
            if (!output.is(item((String) row[2])) || output.getCount() != (int) row[3]) {
                helper.fail("Press recipe " + row[1] + " + " + row[0] + " gave " + output); return;
            }
        }
        if (!PressRecipes.getOutput(new ItemStack(item("plate_gunmetal")),
                new ItemStack(item("stamp_9"))).is(item("casing_small"))
                || !PressRecipes.getOutput(new ItemStack(item("plate_gunmetal")),
                new ItemStack(item("stamp_44"))).isEmpty()
                || PressRecipes.recipeCount() != 40 || PressRecipes.recipeCount(StampType.FLAT) != 11
                || PressRecipes.recipeCount(StampType.PLATE) != 13 || PressRecipes.recipeCount(StampType.WIRE) != 11
                || PressRecipes.recipeCount(StampType.CIRCUIT) != 1
                || PressRecipes.recipeCount(StampType.C9) != 2 || PressRecipes.recipeCount(StampType.C50) != 2) {
            helper.fail("Press casing recipe table changed"); return;
        }
        // Recipes blocked on unported fluid-dictionary ingredients or the magic table stay absent.
        for (String absent : new String[]{"gun_kit_1", "gun_kit_2", "can_creature", "canned_bhole",
                "canned_fist", "canned_recursion", "taurun_helmet", "loot_10", "mysteryshovel", "ingot_chainsteel"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", absent)).isPresent()) {
                helper.fail("Invented crafting recipe hbm:" + absent); return;
            }
        }
        helper.succeed();
    }

    private static ItemStack itemFor(String key) {
        if (key.equals("minecraft:iron_ingot")) return new ItemStack(Items.IRON_INGOT);
        if (key.equals("minecraft:oak_planks")) return new ItemStack(Items.OAK_PLANKS);
        if (key.equals("minecraft:potato")) return new ItemStack(Items.POTATO);
        if (key.equals("minecraft:carrot")) return new ItemStack(Items.CARROT);
        if (key.equals("minecraft:sugar")) return new ItemStack(Items.SUGAR);
        if (key.equals("minecraft:gold_nugget")) return new ItemStack(Items.GOLD_NUGGET);
        if (key.equals("minecraft:stick")) return new ItemStack(Items.STICK);
        if (key.equals("minecraft:potion")) return new ItemStack(Items.POTION);
        return stack(key);
    }

    private static TransientCraftingContainer grid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        }, 3, 3);
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void lootPoolDefinitionsStillMatchAndResolveAll(GameTestHelper helper) {
        Object[][] expected = {
                {LootPoolsPile.POOL_PILE_HIVE, 23, 197}, {LootPoolsPile.POOL_PILE_BONES, 3, 17},
                {LootPoolsPile.POOL_PILE_CAPS, 3, 24}, {LootPoolsPile.POOL_PILE_MED_SYRINGE, 3, 20},
                {LootPoolsPile.POOL_PILE_MED_PILLS, 4, 40}, {LootPoolsPile.POOL_PILE_MAKESHIFT_GUN, 1, 10},
                {LootPoolsPile.POOL_PILE_MAKESHIFT_WRENCH, 1, 10}, {LootPoolsPile.POOL_PILE_MAKESHIFT_PLATES, 1, 10},
                {LootPoolsPile.POOL_PILE_MAKESHIFT_WIRE, 1, 10}, {LootPoolsPile.POOL_PILE_NUKE_STORAGE, 3, 70},
                {LootPoolsPile.POOL_PILE_OF_GARBAGE, 23, 410}, {LootPoolsPile.POOL_PILE_MECHANICAL, 7, 340},
                {LootPoolsPile.POOL_PILE_GEAR, 11, 340}, {LootPoolsPile.POOL_PILE_SUPPLIES, 7, 160}};
        if (LootPool.poolNames().size() != expected.length) {
            helper.fail("Pool name count changed: " + LootPool.poolNames().size()); return;
        }
        for (Object[] row : expected) {
            List<LootPool.Entry> definition = LootPool.definition((String) row[0]);
            int weight = definition.stream().mapToInt(LootPool.Entry::weight).sum();
            if (definition.size() != (int) row[1] || weight != (int) row[2]) {
                helper.fail(row[0] + " definition is " + definition.size() + " entries / weight " + weight
                        + " instead of " + row[1] + "/" + row[2]); return;
            }
            for (LootPool.Entry entry : definition) {
                if (!resolves(entry)) {
                    helper.fail(row[0] + " still has an unresolved entry " + entry.itemId()); return;
                }
            }
        }
        if (!"hbm:ash_wood".equals(LootPool.definition(LootPoolsPile.POOL_PILE_OF_GARBAGE).get(7).itemId())) {
            helper.fail("powder_ash meta 0 is not mapped to ash_wood"); return;
        }
        for (String ash : new String[]{"ash_wood", "ash_coal", "ash_misc", "ash_fly", "ash_soot", "ash_fullerene"}) {
            if (item(ash) == Items.AIR) { helper.fail("Missing flattened ash variant " + ash); return; }
        }
        // Direct picks for every previously unresolved pool entry.
        Object[][] picks = {
                {LootPoolsPile.POOL_PILE_HIVE, 104, "ammo_g40_he"}, {LootPoolsPile.POOL_PILE_HIVE, 106, "bottle_nuka"},
                {LootPoolsPile.POOL_PILE_HIVE, 126, "bottle_quantum"}, {LootPoolsPile.POOL_PILE_MED_PILLS, 35, "siox"},
                {LootPoolsPile.POOL_PILE_MAKESHIFT_WRENCH, 0, "wrench"}, {LootPoolsPile.POOL_PILE_MECHANICAL, 0, "defuser"},
                {LootPoolsPile.POOL_PILE_GEAR, 70, "canteen_vodka"},
                {LootPoolsPile.POOL_PILE_GEAR, 110, "casing_small_steel"}, {LootPoolsPile.POOL_PILE_GEAR, 140, "casing_small"},
                {LootPoolsPile.POOL_PILE_GEAR, 180, "casing_buckshot"}, {LootPoolsPile.POOL_PILE_GEAR, 260, "taurun_helmet"},
                {LootPoolsPile.POOL_PILE_GEAR, 280, "taurun_plate"}, {LootPoolsPile.POOL_PILE_GEAR, 300, "taurun_legs"},
                {LootPoolsPile.POOL_PILE_GEAR, 320, "taurun_boots"}, {LootPoolsPile.POOL_PILE_SUPPLIES, 120, "ammo_container"}};
        for (Object[] pick : picks) {
            ItemStack result = LootPool.getStack((String) pick[0], new QueueRandom((int) pick[1], 0));
            if (!result.is(item((String) pick[2]))) {
                helper.fail(pick[0] + " roll " + pick[1] + " gave " + result + " instead of " + pick[2]); return;
            }
        }
        ItemStack ashPick = LootPool.getStack(LootPoolsPile.POOL_PILE_OF_GARBAGE, new QueueRandom(200, 1));
        if (!ashPick.is(item("ash_wood")) || ashPick.getCount() != 1) {
            helper.fail("POOL_PILE_OF_GARBAGE roll 200/1 gave " + ashPick + " instead of 1 x ash_wood"); return;
        }
        // Pile layouts now contain only resolved non-empty stacks.
        Level level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        for (String layout : new String[]{"LOOT_MEDICINE", "LOOT_MAKESHIFT_GUN", "LOOT_SHIT", "LOOT_MECHANICAL",
                "LOOT_GEAR", "LOOT_SUPPLIES", "LOOT_GLYPHID_HIVE"}) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            LootGenerator.setBlock(level, pos);
            LootGenerator.applyLoot(level, pos, layout, RandomSource.create(99));
            if (!(level.getBlockEntity(pos) instanceof com.hbm.port.block.ladders.LootPile pile) || pile.items().isEmpty()
                    || pile.items().stream().anyMatch(entry -> entry.stack().isEmpty())) {
                helper.fail("Loot layout " + layout + " produced an empty or unresolved stack"); return;
            }
        }
        // Flare gun, meteor and booklet layouts: only meteor stays a documented no-op (MKU book).
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        LootGenerator.setBlock(level, pos);
        LootGenerator.applyLoot(level, pos, LootGenerator.LOOT_FLAREGUN, RandomSource.create(1));
        if (!(level.getBlockEntity(pos) instanceof com.hbm.port.block.ladders.LootPile flare)
                || flare.items().isEmpty()
                || flare.items().stream().anyMatch(entry -> entry.stack().isEmpty())
                || flare.items().stream().noneMatch(entry -> entry.stack().is(item("gun_flaregun")))
                || flare.items().size() < 4 || flare.items().size() > 7) {
            helper.fail("Flare gun layout did not resolve the ported flare gun and G26 rounds"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void bobmazonRestoredOffersAndCounts(GameTestHelper helper) {
        if (BobmazonOffers.STANDARD.size() != 34 || BobmazonOffers.SPECIAL.size() != 55
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.STANDARD) != 34
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.SPECIAL) != 55
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.STANDARD) != 11
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.SPECIAL) != 18) {
            helper.fail("Bobmazon counts/pages changed"); return;
        }
        if (BobmazonOffers.STANDARD_SKIPPED.size() != 0 || !BobmazonOffers.SPECIAL_SKIPPED.isEmpty()) {
            helper.fail("Bobmazon skipped table sizes changed"); return;
        }
        Object[][] standard = {{3, "hbm:gun_kit_1", 1, BobmazonOffers.Requirement.ASSEMBLY, 16, 0, 3},
                {4, "hbm:geiger_counter", 1, BobmazonOffers.Requirement.NONE, 16, 0, 4},
                {5, "hbm:matchstick", 16, BobmazonOffers.Requirement.STEEL, 2, 0, 5},
                {6, "hbm:blueprint_folder", 1, BobmazonOffers.Requirement.ASSEMBLY, 64, 0, 6},
                {7, "hbm:blueprint_folder_discover", 1, BobmazonOffers.Requirement.OIL, 256, 0, 7},
                {8, "hbm:vending_machine", 1, BobmazonOffers.Requirement.CHEMICS, 64, 0, 8},
                {9, "hbm:vending_machine", 1, BobmazonOffers.Requirement.CHEMICS, 64, 0, 9},
                {10, "minecraft:jungle_sapling", 1, BobmazonOffers.Requirement.STEEL, 12, 9, 10}};
        for (Object[] row : standard) {
            BobmazonOffers.Offer offer = BobmazonOffers.STANDARD.get((int) row[0]);
            if (!offer.itemId().equals(row[1]) || offer.count() != (int) row[2] || offer.requirement() != row[3]
                    || offer.cost() != (int) row[4] || offer.rating() != (int) row[5]
                    || offer.sourceIndex() != (int) row[6] || offer.item() == Items.AIR) {
                helper.fail("Standard offer " + row[0] + " changed: " + offer); return;
            }
        }
        if (!"true".equals(BobmazonOffers.STANDARD.get(9).stack().getOrCreateTagElement("BlockStateTag")
                .getString("snacks"))) {
            helper.fail("vending_machine:1 is not the snacks BlockStateTag variant"); return;
        }
        Object[][] special = {{17, "hbm:ammo_container", 16, BobmazonOffers.Requirement.STEEL, 5, 0, 17},
                {18, "hbm:nuke_starter_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 18},
                {19, "hbm:nuke_advanced_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 19},
                {20, "hbm:nuke_commercially_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 20},
                {21, "hbm:boy_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 21},
                {22, "hbm:prototype_kit", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 22},
                {23, "hbm:missile_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 23},
                {24, "hbm:jetpack_vector", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 24},
                {25, "hbm:jetpack_tank", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 25},
                {26, "hbm:gun_kit_1", 1, BobmazonOffers.Requirement.STEEL, 1, 0, 26},
                {27, "hbm:gun_kit_2", 1, BobmazonOffers.Requirement.STEEL, 3, 0, 27},
                {28, "hbm:struct_launcher_core", 1, BobmazonOffers.Requirement.STEEL, 3, 0, 28},
                {29, "hbm:struct_launcher_core_large", 1, BobmazonOffers.Requirement.STEEL, 3, 0, 29},
                {30, "hbm:struct_launcher", 40, BobmazonOffers.Requirement.STEEL, 7, 0, 30},
                {31, "hbm:struct_scaffold", 11, BobmazonOffers.Requirement.STEEL, 7, 0, 31},
                {32, "hbm:loot_10", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 32},
                {33, "hbm:loot_15", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 33},
                {34, "hbm:loot_misc", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 34},
                {35, "hbm:crate_can", 1, BobmazonOffers.Requirement.STEEL, 1, 0, 35},
                {36, "hbm:crate_ammo", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 36},
                {37, "hbm:crucible", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 37},
                {38, "hbm:spawn_chopper", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 38},
                {39, "hbm:spawn_worm", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 39},
                {40, "hbm:spawn_ufo", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 40},
                {41, "hbm:sat_laser", 1, BobmazonOffers.Requirement.HIDDEN, 8, 0, 41},
                {42, "hbm:sat_gerald", 1, BobmazonOffers.Requirement.HIDDEN, 32, 0, 42},
                {43, "hbm:billet_yharonite", 4, BobmazonOffers.Requirement.HIDDEN, 16, 0, 43},
                {44, "hbm:ingot_chainsteel", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 44},
                {45, "hbm:ingot_electronium", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 45},
                {46, "hbm:book_of_", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 46},
                {47, "hbm:mese_pickaxe", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 47},
                {48, "hbm:mysteryshovel", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 48},
                {49, "hbm:ntm_dirt", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 49},
                {50, "hbm:euphemium_kit", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 50},
                {51, "hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 51},
                {52, "hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 52},
                {53, "hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 53},
                {54, "hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 32, 0, 54}};
        for (Object[] row : special) {
            BobmazonOffers.Offer offer = BobmazonOffers.SPECIAL.get((int) row[0]);
            if (!offer.itemId().equals(row[1]) || offer.count() != (int) row[2] || offer.requirement() != row[3]
                    || offer.cost() != (int) row[4] || offer.rating() != (int) row[5] || offer.sourceIndex() != (int) row[6]
                    || offer.item() == Items.AIR) {
                helper.fail("Special offer " + row[0] + " changed: " + offer); return;
            }
        }
        if (BobmazonOffers.SPECIAL.get(37).stack().getDamageValue() != 3) {
            helper.fail("crucible:3 offer is not damage 3"); return;
        }
        ItemStack fusion = BobmazonOffers.SPECIAL.get(51).stack();
        if (!fusion.is(KitRegistration.KIT_CUSTOM.get()) || KitCustomItem.readStacks(fusion).size() != 20
                || !"§rFusion Man".equals(fusion.getHoverName().getString())
                || KitCustomItem.getColor(fusion, 1) != 0xFF00FF || KitCustomItem.getColor(fusion, 2) != 0x800080) {
            helper.fail("Fusion Man kit payload changed"); return;
        }
        ItemStack nut = BobmazonOffers.SPECIAL.get(53).stack();
        if (!nut.is(KitRegistration.KIT_CUSTOM.get()) || KitCustomItem.readStacks(nut).size() != 4
                || !"The Nut Bucket".equals(nut.getHoverName().getString())) {
            helper.fail("The Nut Bucket kit payload changed"); return;
        }
        int capsS = 0;
        int capsP = 0;
        int steelS = 0;
        int steelP = 0;
        int hidden = 0;
        int single = 0;
        for (BobmazonOffers.Offer offer : BobmazonOffers.STANDARD) {
            capsS += offer.cost();
            if (offer.requirement() == BobmazonOffers.Requirement.STEEL) steelS++;
        }
        for (BobmazonOffers.Offer offer : BobmazonOffers.SPECIAL) {
            capsP += offer.cost();
            if (offer.requirement() == BobmazonOffers.Requirement.STEEL) steelP++;
            if (offer.requirement() == BobmazonOffers.Requirement.HIDDEN) hidden++;
            if (offer.count() == 1) single++;
        }
        if (capsS != 1496 || capsP != 623 || steelS != 6 || steelP != 41 || hidden != 14 || single != 35) {
            helper.fail("Bobmazon derived table changed: " + capsS + "/" + capsP + " caps " + steelS + "/" + steelP
                    + " steel " + hidden + " hidden " + single + " single"); return;
        }
        for (int i = 0; i < BobmazonOffers.SPECIAL.size(); i++) {
            if (BobmazonOffers.SPECIAL.get(i).sourceIndex() < BobmazonOffers.SPECIAL.get(Math.max(0, i - 1)).sourceIndex()) {
                helper.fail("Special offer sourceIndex order broken at " + i); return;
            }
        }
        for (int i = 0; i < BobmazonOffers.STANDARD.size(); i++) {
            if (BobmazonOffers.STANDARD.get(i).sourceIndex() < BobmazonOffers.STANDARD.get(Math.max(0, i - 1)).sourceIndex()) {
                helper.fail("Standard offer sourceIndex order broken at " + i); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void crateLootPoolsResolveRestoredItems(GameTestHelper helper) {
        Map<String, Integer> supply = poolCounts(CrateLoot.SUPPLY.pool());
        Map<String, Integer> metal = poolCounts(CrateLoot.METAL.pool());
        Map<String, Integer> red = poolCounts(CrateLoot.RED.pool());
        Map<String, Integer> can = poolCounts(CrateLoot.CAN.pool());
        Map<String, Integer> weapon = poolCounts(CrateLoot.WEAPON.pool());
        Map<String, Integer> lead = poolCounts(CrateLoot.LEAD.pool());
        if (!supply.containsKey("ammo_container") || supply.get("ammo_container") != 2
                || !metal.containsKey("machine_reactor") || metal.get("machine_reactor") != 6
                || red.size() != 14
                || !red.containsKey("mysteryshovel") || !red.containsKey("bottle_sparkle") || !red.containsKey("bottle_rad")
                || !red.containsKey("ntm_dirt") || !red.containsKey("gun_autoshotgun_sexy")
                || !red.containsKey("ammo_m44_equestrian") || !red.containsKey("ammo_g12_equestrian")
                || !red.containsKey("ammo_bmg50_equestrian")
                || can.size() != 36 || can.values().stream().anyMatch(weight -> weight != 1)
                || !weapon.containsKey("gun_light_revolver") || !weapon.containsKey("gun_maresleg")
                || !weapon.containsKey("gun_heavy_revolver") || !weapon.containsKey("gun_greasegun")
                || !weapon.containsKey("gun_panzerschreck") || !weapon.containsKey("gun_fliegerfaust")
                || !weapon.containsKey("gun_liberator") || !weapon.containsKey("gun_flaregun")
                || lead.size() != 23) {
            helper.fail("Crate pools changed: supply=" + supply.size() + " metal=" + metal.size()
                    + " red=" + red.size() + " can=" + can.size() + " weapon=" + weapon.size() + " lead=" + lead.size());
            return;
        }
        for (String food : new String[]{"canned_beef", "canned_bhole", "canned_fist", "canned_recursion",
                "canned_bark", "can_smart", "can_creature", "can_redbomb", "can_mrsugar", "can_overcharge",
                "can_luna", "can_bepis", "can_breen", "pudding"}) {
            if (!can.containsKey(food)) { helper.fail("CAN crate pool is missing " + food); return; }
        }
        RandomSource random = RandomSource.create(1234);
        for (int i = 0; i < 60; i++) {
            for (CrateLoot loot : new CrateLoot[]{CrateLoot.SUPPLY, CrateLoot.LEAD, CrateLoot.METAL,
                    CrateLoot.RED, CrateLoot.CAN, CrateLoot.WEAPON}) {
                List<ItemStack> rolled = loot.contents(random);
                int min = loot == CrateLoot.CAN ? 5 : loot == CrateLoot.WEAPON ? 1 : loot == CrateLoot.RED ? 14 : 3;
                int max = loot == CrateLoot.CAN ? 8 : loot == CrateLoot.WEAPON ? 25 : loot == CrateLoot.RED ? 14 : 5;
                if (rolled.size() < min || rolled.size() > max || rolled.stream().anyMatch(ItemStack::isEmpty)) {
                    helper.fail("Crate " + loot + " rolled " + rolled.size() + " stacks"); return;
                }
            }
        }
        // Ammo crate now includes ammo_g40_he (2-4 rounds) and no unresolved entry.
        boolean sawG40 = false;
        for (int seed = 0; seed < 50; seed++) {
            for (ItemStack stack : CrateLoot.AMMO.contents(RandomSource.create(seed))) {
                if (stack.is(item("ammo_g40_he"))) {
                    sawG40 = true;
                    if (stack.getCount() < 2 || stack.getCount() > 4) {
                        helper.fail("ammo_g40_he ammo crate count " + stack.getCount()); return;
                    }
                }
            }
        }
        if (!sawG40) { helper.fail("Ammo crate never rolled ammo_g40_he"); return; }
        helper.succeed();
    }

    private static Map<String, Integer> poolCounts(List<ItemStack> pool) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ItemStack stack : pool) {
            if (stack.isEmpty()) continue;
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key != null) counts.merge(key.getPath(), 1, Integer::sum);
        }
        return counts;
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void lootCratesContainMissileParts(GameTestHelper helper) {
        List<ItemCustomMissilePart> expected10 = new ArrayList<>();
        List<ItemCustomMissilePart> expected15 = new ArrayList<>();
        List<ItemCustomMissilePart> expectedMisc = new ArrayList<>();
        for (var object : MissileParts.all()) {
            if (!(object.get() instanceof ItemCustomMissilePart part) || part.rarity == null) continue;
            if (part.type == PartType.FUSELAGE) {
                if (part.top == PartSize.SIZE_10) expected10.add(part);
                if (part.top == PartSize.SIZE_15) expected15.add(part);
            } else expectedMisc.add(part);
        }
        if (LootCrateItem.list(LootCrateItem.Kind.LOOT_10).size() != expected10.size()
                || LootCrateItem.list(LootCrateItem.Kind.LOOT_15).size() != expected15.size()
                || LootCrateItem.list(LootCrateItem.Kind.LOOT_MISC).size() != expectedMisc.size()
                || !LootCrateItem.list(LootCrateItem.Kind.LOOT_10).equals(expected10)
                || !LootCrateItem.list(LootCrateItem.Kind.LOOT_15).equals(expected15)
                || !LootCrateItem.list(LootCrateItem.Kind.LOOT_MISC).equals(expectedMisc)
                || expected10.isEmpty() || expected15.isEmpty() || expectedMisc.isEmpty()) {
            helper.fail("Loot crate part lists changed: " + expected10.size() + "/" + expected15.size()
                    + "/" + expectedMisc.size()); return;
        }
        LOGGER.info("loot2 missile part lists: 10={} 15={} misc={}", expected10.size(), expected15.size(), expectedMisc.size());
        Random deterministic = new Random(7);
        for (int i = 0; i < 50; i++) {
            if (!expectedMisc.contains(LootCrateItem.choose(expectedMisc, deterministic))) {
                helper.fail("Loot crate choose returned a part outside the list"); return;
            }
        }
        Object[][] crates = {{"loot_10", LootCrateItem.Kind.LOOT_10}, {"loot_15", LootCrateItem.Kind.LOOT_15},
                {"loot_misc", LootCrateItem.Kind.LOOT_MISC}};
        for (Object[] row : crates) {
            Player player = helper.makeMockSurvivalPlayer();
            putInHand(player, new ItemStack(item((String) row[0])));
            ItemStack crate = player.getMainHandItem();
            if (!startsUse(item((String) row[0]), player)) {
                helper.fail(row[0] + " refused to open"); return;
            }
            if (!crate.isEmpty()) { helper.fail(row[0] + " was not consumed"); return; }
            int parts = 0;
            for (ItemStack stack : player.getInventory().items) {
                if (stack.getItem() instanceof ItemCustomMissilePart part
                        && LootCrateItem.list((LootCrateItem.Kind) row[1]).contains(part)) parts += stack.getCount();
            }
            if (parts != 1) { helper.fail(row[0] + " gave " + parts + " parts instead of 1"); return; }
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void ammoContainerAndRepairKitBehave(GameTestHelper helper) {
        // Normal container: one default ammo stack for a held gun (light revolver -> 12 x M357_SP).
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        player.getInventory().setItem(1, new ItemStack(item("gun_light_revolver")));
        putInHand(player, new ItemStack(item("ammo_container")));
        ItemStack container = player.getMainHandItem();
        HbmSounds.startRecording();
        boolean opened = startsUse(item("ammo_container"), player);
        List<HbmSounds.Played> played = HbmSounds.recorded();
        HbmSounds.stopRecording();
        if (!opened || !container.isEmpty() || count(player, item("ammo_m357_sp")) != 12
                || played.stream().noneMatch(play -> play.key().equals("item.unpack"))) {
            helper.fail("ammo_container did not give 12 M357_SP / consume / play item.unpack: "
                    + count(player, item("ammo_m357_sp")) + " " + played); return;
        }
        // Makeshift container halves (ceil) and skips the expensive default (gun_fatman).
        Player alt = helper.makeMockSurvivalPlayer();
        alt.getInventory().clearContent();
        alt.getInventory().setItem(1, new ItemStack(item("gun_fatman")));
        putInHand(alt, new ItemStack(item("ammo_container_alt")));
        ItemStack altContainer = alt.getMainHandItem();
        startsUse(item("ammo_container_alt"), alt);
        if (altContainer.isEmpty() || count(alt, item("ammo_nuke_standard")) != 0) {
            helper.fail("makeshift ammo_container consumed itself or gave fatman ammo"); return;
        }
        alt.getInventory().setItem(1, new ItemStack(item("gun_light_revolver")));
        ItemStack alt2 = new ItemStack(item("ammo_container_alt"));
        putInHand(alt, alt2);
        startsUse(item("ammo_container_alt"), alt);
        if (!alt2.isEmpty() || count(alt, item("ammo_m357_sp")) != 6) {
            helper.fail("makeshift ammo_container gave " + count(alt, item("ammo_m357_sp")) + " instead of ceil(12/2)=6");
            return;
        }
        // Repair kit: repairs 25% of max durability in the hotbar, wears by one, plays its sound.
        Player mechanic = helper.makeMockSurvivalPlayer();
        mechanic.getInventory().clearContent();
        ItemStack gun = new ItemStack(item("gun_light_revolver"));
        GunConfig config = ((ItemGunBase) gun.getItem()).getConfig(gun, 0);
        float maxDura = config.getDurability(gun);
        float startWear = maxDura * 0.5F;
        ItemGunBase.setWear(gun, 0, startWear);
        mechanic.getInventory().setItem(1, gun);
        ItemStack kit = new ItemStack(item("gun_kit_1"));
        putInHand(mechanic, kit);
        HbmSounds.startRecording();
        startsUse(item("gun_kit_1"), mechanic);
        played = HbmSounds.recorded();
        HbmSounds.stopRecording();
        float expectedWear = Math.max(0F, startWear - maxDura * 0.25F);
        if (Math.abs(ItemGunBase.getWear(gun, 0) - expectedWear) > EPS || kit.getDamageValue() != 1
                || played.stream().noneMatch(play -> play.key().equals("item.spray"))) {
            helper.fail("gun_kit_1 repair/sound/durability wrong: wear=" + ItemGunBase.getWear(gun, 0)
                    + " expected=" + expectedWear + " damage=" + kit.getDamageValue() + " sounds=" + played); return;
        }
        ItemStack kit2 = new ItemStack(item("gun_kit_2"));
        putInHand(mechanic, kit2);
        HbmSounds.startRecording();
        startsUse(item("gun_kit_2"), mechanic);
        played = HbmSounds.recorded();
        HbmSounds.stopRecording();
        if (kit2.getDamageValue() != 1 || ItemGunBase.getWear(gun, 0) > EPS
                || played.stream().noneMatch(play -> play.key().equals("item.repair"))) {
            helper.fail("gun_kit_2 did not repair/wear/play item.repair: wear=" + ItemGunBase.getWear(gun, 0)
                    + " damage=" + kit2.getDamageValue() + " sounds=" + played); return;
        }
        // A gun outside the hotbar is not repaired.
        Player bench = helper.makeMockSurvivalPlayer();
        bench.getInventory().clearContent();
        ItemStack storageGun = new ItemStack(item("gun_light_revolver"));
        ItemGunBase.setWear(storageGun, 0, startWear);
        bench.getInventory().setItem(12, storageGun);
        ItemStack lazyKit = new ItemStack(item("gun_kit_1"));
        putInHand(bench, lazyKit);
        startsUse(item("gun_kit_1"), bench);
        if (Math.abs(ItemGunBase.getWear(storageGun, 0) - startWear) > EPS || lazyKit.getDamageValue() != 0) {
            helper.fail("Repair kit repaired a slot outside the hotbar or wore without repairing"); return;
        }
        player.discard();
        alt.discard();
        mechanic.discard();
        bench.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void stillBlockedItemsAndReasonsStayDocumented(GameTestHelper helper) {
        for (String id : new String[]{
                "loot_20", "ingot_steel_dusted", "blades_desh", "chlorophyte_pickaxe", "plate_rubber",
                "loot_20", "ingot_steel_dusted", "blades_desh", "chlorophyte_pickaxe", "plate_rubber",
                "cell_anti_schrabidium", "casing_bag", "stamp_book",
                "diamond_gavel", "lead_gavel",
                "balefire_and_steel", "page_of_1", "canned_conserve", "pipe_lead"}) {
            if (item(id) != Items.AIR) { helper.fail("Blocked item hbm:" + id + " unexpectedly registered"); return; }
        }
        if (EnumAmmo.byId("g26_flare") == null || EnumAmmo.byId("g26_flare_supply") == null
                || EnumAmmo.byId("g26_flare_weapon") == null) {
            helper.fail("G26 flare ammo must be present after the tenth weapon slice"); return;
        }
        Set<String> skippedIds = new HashSet<>();
        for (BobmazonOffers.Skipped skipped : BobmazonOffers.skipped(BobmazonOffers.CatalogKind.STANDARD)) {
            skippedIds.add(skipped.item());
            if (skipped.reason().isEmpty()) { helper.fail("Standard skipped offer lacks a reason"); return; }
        }
        for (BobmazonOffers.Skipped skipped : BobmazonOffers.skipped(BobmazonOffers.CatalogKind.SPECIAL)) {
            skippedIds.add(skipped.item());
            if (skipped.reason().isEmpty()) { helper.fail("Special skipped offer lacks a reason"); return; }
        }
        if (!skippedIds.isEmpty()) {
            helper.fail("No Bobmazon offer should stay skipped after weapons1, got " + skippedIds); return;
        }
        if (!helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "rod_of_discord")).isEmpty()) {
            helper.fail("rod_of_discord must stay a book-GUI recipe, not a crafting-table recipe"); return;
        }
        // MagicRecipes open through book_of_, and the three expressible recipes resolve.
        for (String recipeOut : new String[]{"rod_of_discord", "mysteryshovel", "ingot_electronium"}) {
            if (MagicBookRecipes.all().stream().noneMatch(r -> r.output().equals("hbm:" + recipeOut))) {
                helper.fail("Missing book recipe output " + recipeOut); return;
            }
        }
        // Crate weapon pool keeps relative weights of its eight ported guns (40 total).
        int weaponWeight = CrateLoot.WEAPON.pool().size();
        if (weaponWeight != 40) { helper.fail("Weapon crate resolved weight is " + weaponWeight + " instead of 40"); return; }
        // Blocked recipes stay absent rather than being invented.
        for (String absent : new String[]{"can_creature", "gun_kit_1", "gun_kit_2", "mese_pickaxe",
                "jetpack_tank", "book_of_", "crucible", "wings_limp", "inf_water"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", absent)).isPresent()) {
                helper.fail("Unexpected recipe hbm:" + absent); return;
            }
        }
        // Ingot chainsteel has no anvil smithing recipe because ingot_steel_dusted is unported.
        if (item("ingot_steel_dusted") != Items.AIR) { helper.fail("ingot_steel_dusted unexpectedly exists"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "loot2")
    public static void hotItemMatchstickAndMysteryShovelBehave(GameTestHelper helper) {
        // Matchstick lights the faced air block and is consumed once.
        Level level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        BlockPos above = base.above();
        level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        ItemStack matches = new ItemStack(item("matchstick"), 3);
        putInHand(player, matches);
        UseOnContext context = new UseOnContext(level, player, InteractionHand.MAIN_HAND, matches,
                new BlockHitResult(Vec3.atCenterOf(base), net.minecraft.core.Direction.UP, base, false));
        if (item("matchstick").useOn(context) != net.minecraft.world.InteractionResult.CONSUME
                || !level.getBlockState(above).is(Blocks.FIRE) || matches.getCount() != 2) {
            helper.fail("Matchstick did not place fire and consume one match"); return;
        }
        // Creative matchstick places fire without consuming.
        Player creative = helper.makeMockPlayer();
        creative.getAbilities().instabuild = true;
        creative.getInventory().clearContent();
        ItemStack creativeMatches = new ItemStack(item("matchstick"), 2);
        putInHand(creative, creativeMatches);
        BlockPos base2 = base.east(2);
        level.setBlockAndUpdate(base2, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base2.above(), Blocks.AIR.defaultBlockState());
        UseOnContext creativeContext = new UseOnContext(level, creative, InteractionHand.MAIN_HAND, creativeMatches,
                new BlockHitResult(Vec3.atCenterOf(base2), net.minecraft.core.Direction.UP, base2, false));
        item("matchstick").useOn(creativeContext);
        if (!level.getBlockState(base2.above()).is(Blocks.FIRE) || creativeMatches.getCount() != 2) {
            helper.fail("Creative matchstick consumed a match or placed no fire"); return;
        }
        // Mystery shovel removes the ported ntm_dirt block and drops three ingot_u238m2 stacks.
        BlockPos dirtPos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(dirtPos, KitRegistration.NTM_DIRT.get().defaultBlockState());
        UseOnContext shovelContext = new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack("mysteryshovel"),
                new BlockHitResult(Vec3.atCenterOf(dirtPos), net.minecraft.core.Direction.UP, dirtPos, false));
        if (item("mysteryshovel").useOn(shovelContext) != net.minecraft.world.InteractionResult.CONSUME) {
            helper.fail("mysteryshovel did not consume the ntm_dirt block"); return;
        }
        if (!level.getBlockState(dirtPos).isAir()) { helper.fail("mysteryshovel left ntm_dirt in place"); return; }
        List<ItemEntity> droppings = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(dirtPos).inflate(2D), entity -> entity.getItem().is(item("ingot_u238m2")));
        if (droppings.size() != 3) {
            helper.fail("mysteryshovel dropped " + droppings.size() + " ingot_u238m2 stacks instead of 3"); return;
        }
        for (ItemEntity drop : droppings) drop.discard();
        helper.succeed();
    }

    private static class QueueRandom implements RandomSource {
        private final int[] values;
        private int index;

        QueueRandom(int... values) {
            this.values = values.length == 0 ? new int[]{0} : values;
        }

        @Override public RandomSource fork() { return this; }
        @Override public net.minecraft.world.level.levelgen.PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return 0; }
        @Override public int nextInt(int bound) {
            int value = values[index++ % values.length];
            return bound <= 0 ? 0 : Math.floorMod(value, bound);
        }
        @Override public long nextLong() { return 0L; }
        @Override public boolean nextBoolean() { return false; }
        @Override public float nextFloat() { return 0F; }
        @Override public double nextDouble() { return 0D; }
        @Override public double nextGaussian() { return 0D; }
    }

    private static String readResource(String path) {
        try (InputStream stream = Loot2GameTests.class.getResourceAsStream(path)) {
            return stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return "";
        }
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = Loot2GameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    private Loot2GameTests() { }
}
