package com.hbm.port.item.food;

import com.hbm.port.HbmPort;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the 1.7.10 food pass: registration, model and texture resources, stack sizes,
 * the original nutrition/saturation table, the original effects and eating behaviour.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FoodGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private record EffectExpect(MobEffect effect, int duration, int amplifier) { }

    /** id, nutrition, saturation modifier, stack size. */
    private static final Object[][] FOOD_TABLE = {
            {"ingot_smore", 10, 20F, 64},
            {"lemon", 3, 0.5F, 64},
            {"definitelyfood", 3, 0.5F, 64},
            {"med_ipecac", 0, 0F, 64},
            {"med_ptsd", 0, 0F, 64},
            {"loops", 4, 0.25F, 64},
            {"loop_stew", 10, 0.5F, 1},
            {"spongebob_macaroni", 5, 1F, 64},
            {"bio_wafer", 4, 2F, 64},
            {"fooditem", 2, 5F, 64},
            {"twinkie", 3, 0.25F, 64},
            {"static_sandwich", 6, 1F, 64},
            {"pudding", 6, 1F, 64},
            {"nugget", 200, 1F, 64},
            {"cheese", 5, 0.75F, 64},
            {"cheese_quesadilla", 8, 1F, 64},
            {"glyphid_meat", 3, 0.5F, 64},
            {"glyphid_meat_grilled", 8, 0.75F, 64},
            {"cotton_candy", 5, 0.6F, 64},
            {"glowing_stew", 6, 0.6F, 1},
            {"balefire_scrambled", 6, 0.6F, 1},
            {"balefire_and_ham", 6, 0.6F, 1},
            {"apple_euphemium", 20, 100F, 1},
            {"schnitzel_vegan", 0, 0.6F, 64},
            {"mucho_mango", 10, 0.6F, 64},
            {"canned_beef", 8, 0.75F, 64},
            {"canned_tuna", 4, 0.75F, 64},
            {"canned_mystery", 6, 0.5F, 64},
            {"canned_pashtet", 4, 0.5F, 64},
            {"canned_cheese", 3, 1F, 64},
            {"canned_slime", 15, 5F, 64},
            {"canned_milk", 5, 0.25F, 64},
            {"canned_ass", 6, 0.75F, 64},
            {"canned_pizza", 8, 75F, 64},
            {"canned_tube", 2, 0.25F, 64},
            {"canned_tomato", 4, 0.5F, 64},
            {"canned_asbestos", 7, 1F, 64},
            {"canned_hotdogs", 5, 0.75F, 64},
            {"canned_leftovers", 1, 0.1F, 64},
            {"canned_yogurt", 3, 0.5F, 64},
            {"canned_stew", 5, 0.5F, 64},
            {"canned_chinese", 6, 0.1F, 64},
            {"canned_oil", 3, 1F, 64},
            {"canned_spam", 8, 1F, 64},
            {"canned_fried", 10, 0.75F, 64},
            {"canned_napalm", 6, 1F, 64},
            {"canned_diesel", 6, 1F, 64},
            {"canned_kerosene", 6, 1F, 64},
            {"canned_bark", 2, 1F, 64}};

    private static final Map<String, List<EffectExpect>> EFFECT_TABLE = Map.of(
            "med_ipecac", List.of(new EffectExpect(MobEffects.HUNGER, 50, 49)),
            "med_ptsd", List.of(new EffectExpect(MobEffects.HUNGER, 50, 49)),
            "loop_stew", List.of(
                    new EffectExpect(MobEffects.REGENERATION, 400, 1),
                    new EffectExpect(MobEffects.DAMAGE_RESISTANCE, 1200, 2),
                    new EffectExpect(MobEffects.MOVEMENT_SPEED, 1200, 1),
                    new EffectExpect(MobEffects.DAMAGE_BOOST, 400, 2)),
            "glyphid_meat_grilled", List.of(new EffectExpect(MobEffects.DAMAGE_BOOST, 180, 1)),
            "cotton_candy", List.of(
                    new EffectExpect(MobEffects.POISON, 300, 0),
                    new EffectExpect(MobEffects.WITHER, 100, 0),
                    new EffectExpect(MobEffects.WEAKNESS, 500, 2),
                    new EffectExpect(MobEffects.MOVEMENT_SPEED, 500, 2),
                    new EffectExpect(MobEffects.DAMAGE_RESISTANCE, 600, 4)),
            "apple_euphemium", List.of(
                    new EffectExpect(MobEffects.DAMAGE_RESISTANCE, 2147483647, 120),
                    new EffectExpect(MobEffects.FIRE_RESISTANCE, 2147483647, 0),
                    new EffectExpect(MobEffects.SATURATION, 2147483647, 120)),
            "schnitzel_vegan", List.of(
                    new EffectExpect(MobEffects.BLINDNESS, 200, 0),
                    new EffectExpect(MobEffects.CONFUSION, 600, 0),
                    new EffectExpect(MobEffects.HUNGER, 3600, 4),
                    new EffectExpect(MobEffects.WITHER, 60, 0)),
            "mucho_mango", List.of(new EffectExpect(MobEffects.MOVEMENT_SPEED, 200, 0)));

    @GameTest(template = "empty")
    public static void itemsUseOriginalTextureAndStackSize(GameTestHelper helper) {
        if (FoodRegistration.FOODS.size() != FOOD_TABLE.length) {
            helper.fail("Food registration has " + FoodRegistration.FOODS.size()
                    + " entries instead of the expected " + FOOD_TABLE.length); return;
        }
        for (FoodRegistration.FoodSpec spec : FoodRegistration.FOODS) {
            Item item = BuiltInRegistries.ITEM.get(id(spec.id()));
            if (item == Items.AIR || item != FoodRegistration.item(spec.id())) {
                helper.fail("Missing food item hbm:" + spec.id()); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + spec.id())) {
                helper.fail("hbm:" + spec.id() + " uses translation key " + item.getDescriptionId()); return;
            }
            if (new ItemStack(item).getMaxStackSize() != spec.stack()) {
                helper.fail("hbm:" + spec.id() + " stacks to " + new ItemStack(item).getMaxStackSize()
                        + " instead of " + spec.stack()); return;
            }
            String modelPath = "/assets/hbm/models/item/" + spec.id() + ".json";
            String model = readResource(modelPath);
            if (model == null || !model.contains("\"hbm:item/" + spec.texture() + "\"")) {
                helper.fail("Food model " + modelPath + " does not use hbm:item/" + spec.texture()); return;
            }
            String texturePath = "/assets/hbm/textures/item/" + spec.texture() + ".png";
            byte[] header = readHeader(texturePath);
            if (header == null || !java.util.Arrays.equals(header, PNG_SIGNATURE)) {
                helper.fail("Missing or invalid food texture " + texturePath); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nutritionAndSaturationTableMatchesOriginal(GameTestHelper helper) {
        for (Object[] row : FOOD_TABLE) {
            String name = (String) row[0];
            Item item = FoodRegistration.item(name);
            FoodProperties food = item == null ? null : item.getFoodProperties();
            if (food == null) {
                helper.fail("hbm:" + name + " has no FoodProperties"); return;
            }
            if (food.getNutrition() != (int) row[1]) {
                helper.fail("hbm:" + name + " nutrition is " + food.getNutrition()
                        + " instead of " + row[1]); return;
            }
            if (Math.abs(food.getSaturationModifier() - (float) row[2]) > EPSILON) {
                helper.fail("hbm:" + name + " saturation modifier is " + food.getSaturationModifier()
                        + " instead of " + row[2]); return;
            }
            if (new ItemStack(item).getMaxStackSize() != (int) row[3]) {
                helper.fail("hbm:" + name + " stack size is " + new ItemStack(item).getMaxStackSize()
                        + " instead of " + row[3]); return;
            }
        }
        for (String name : new String[]{"cotton_candy", "apple_euphemium", "mucho_mango"}) {
            if (!FoodRegistration.item(name).getFoodProperties().canAlwaysEat()) {
                helper.fail("hbm:" + name + " lost alwaysEdible"); return;
            }
        }
        for (String name : new String[]{"lemon", "canned_beef", "loop_stew"}) {
            if (FoodRegistration.item(name).getFoodProperties().canAlwaysEat()) {
                helper.fail("hbm:" + name + " unexpectedly became always edible"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void effectsMatchOriginalDurationsAndAmplifiers(GameTestHelper helper) {
        for (Map.Entry<String, List<EffectExpect>> entry : EFFECT_TABLE.entrySet()) {
            FoodProperties food = FoodRegistration.item(entry.getKey()).getFoodProperties();
            if (food == null || food.getEffects().size() != entry.getValue().size()) {
                helper.fail("hbm:" + entry.getKey() + " has the wrong number of food effects"); return;
            }
            for (int i = 0; i < entry.getValue().size(); i++) {
                EffectExpect expected = entry.getValue().get(i);
                var pair = food.getEffects().get(i);
                MobEffectInstance actual = pair.getFirst();
                if (actual.getEffect() != expected.effect()
                        || actual.getDuration() != expected.duration()
                        || actual.getAmplifier() != expected.amplifier()
                        || Math.abs(pair.getSecond() - 1F) > EPSILON) {
                    helper.fail("hbm:" + entry.getKey() + " effect " + i + " is "
                            + actual.getEffect().getDescriptionId() + " " + actual.getDuration() + "/"
                            + actual.getAmplifier() + " chance " + pair.getSecond()); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eatingConsumesOneAndAppliesEffects(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.getFoodData().setFoodLevel(10);
        ItemStack candy = new ItemStack(FoodRegistration.item("cotton_candy"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, candy);
        candy.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        candy.finishUsingItem(player.level(), player);
        if (candy.getCount() != 1) {
            helper.fail("Eating cotton candy consumed " + (2 - candy.getCount()) + " items"); return;
        }
        if (player.getFoodData().getFoodLevel() != 15) {
            helper.fail("Cotton candy restored " + (player.getFoodData().getFoodLevel() - 10)
                    + " hunger instead of 5"); return;
        }
        MobEffectInstance speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
        if (speed == null || speed.getDuration() != 500 || speed.getAmplifier() != 2) {
            helper.fail("Cotton candy did not apply Speed 500/2"); return;
        }
        if (!player.hasEffect(MobEffects.POISON) || !player.hasEffect(MobEffects.WITHER)
                || !player.hasEffect(MobEffects.WEAKNESS) || !player.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
            helper.fail("Cotton candy did not apply all five original effects"); return;
        }

        Player full = helper.makeMockSurvivalPlayer();
        full.getFoodData().setFoodLevel(20);
        ItemStack apple = new ItemStack(FoodRegistration.item("apple_euphemium"));
        full.setItemInHand(InteractionHand.MAIN_HAND, apple);
        apple.getItem().use(full.level(), full, InteractionHand.MAIN_HAND);
        apple.finishUsingItem(full.level(), full);
        if (!apple.isEmpty()) {
            helper.fail("Euphemium apple was not consumed"); return;
        }
        MobEffectInstance resistance = full.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (resistance == null || resistance.getDuration() != 2147483647 || resistance.getAmplifier() != 120) {
            helper.fail("Euphemium apple did not apply Resistance MAX/120"); return;
        }
        if (!full.hasEffect(MobEffects.FIRE_RESISTANCE) || !full.hasEffect(MobEffects.SATURATION)) {
            helper.fail("Euphemium apple did not apply all three original effects"); return;
        }

        Player sick = helper.makeMockSurvivalPlayer();
        sick.getFoodData().setFoodLevel(10);
        ItemStack ipecac = new ItemStack(FoodRegistration.item("med_ipecac"));
        sick.setItemInHand(InteractionHand.MAIN_HAND, ipecac);
        ipecac.getItem().use(sick.level(), sick, InteractionHand.MAIN_HAND);
        ipecac.finishUsingItem(sick.level(), sick);
        MobEffectInstance hunger = sick.getEffect(MobEffects.HUNGER);
        if (ipecac.isEmpty() && hunger != null && hunger.getDuration() == 50 && hunger.getAmplifier() == 49) {
            // The original class also spawned a vomit particle and sound; those are documented as skipped.
        } else {
            helper.fail("Ipecac Syrup did not consume one item or apply Hunger 50/49"); return;
        }
        player.discard();
        full.discard();
        sick.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void countTableAndSkippedItems(GameTestHelper helper) {
        int canned = 0;
        int stews = 0;
        int stackOne = 0;
        int alwaysEdible = 0;
        int withEffects = 0;
        for (FoodRegistration.FoodSpec spec : FoodRegistration.FOODS) {
            if (spec.id().startsWith("canned_")) canned++;
            if (spec.bowl()) stews++;
            if (spec.stack() == 1) stackOne++;
            if (spec.alwaysEdible()) alwaysEdible++;
            if (!spec.effects().isEmpty()) withEffects++;
        }
        if (FoodRegistration.FOODS.size() != 49 || FoodRegistration.creativeItems().size() != 49
                || canned != 24 || stews != 4 || stackOne != 5 || alwaysEdible != 3 || withEffects != 8) {
            helper.fail("Food count table is " + FoodRegistration.FOODS.size() + "/"
                    + FoodRegistration.creativeItems().size() + " total, " + canned + " canned, "
                    + stews + " bowls, " + stackOne + " stack-one, " + alwaysEdible
                    + " always edible, " + withEffects + " with effects"); return;
        }
        // canteen_vodka, bottle_nuka, canned_bhole, canned_fist and canned_recursion are
        // registered by the loot2 slice; this list keeps the food-slice absences only.
        for (String skipped : new String[]{"apple_lead", "apple_schrabidium", "tem_flakes", "crayon",
                "marshmallow", "peas", "pancake", "bomb_waffle", "med_schizophrenia"}) {
            if (BuiltInRegistries.ITEM.get(id(skipped)) != Items.AIR) {
                helper.fail("Skipped food hbm:" + skipped + " is registered"); return;
            }
        }
        helper.succeed();
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static String readResource(String path) {
        try (InputStream stream = FoodGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return null;
        }
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = FoodGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    private FoodGameTests() { }
}
