package com.hbm.port.item.med;

import com.hbm.port.HbmPort;
import com.hbm.port.item.food.FoodRegistration;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the medicine slice: registration with original ids, textures, models and stack
 * sizes, the exact pill effects (including the -100 RAD herbal paste), the first-aid cleanse, the
 * metal and simple syringe self/hit uses with their empty-syringe returns, the taint syringe, the
 * IV blood and experience exchanges, and the reused food-slice ipecac/PTSD items.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MedGameTests {
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final String[] NEW_ITEMS = {
            "pill_herbal", "pill_red", "med_bag",
            "syringe_antidote", "syringe_poison", "syringe_awesome",
            "syringe_metal_stimpak", "syringe_metal_medx", "syringe_metal_psycho", "syringe_metal_super",
            "syringe_taint", "iv_empty", "iv_blood", "iv_xp_empty", "iv_xp"};

    @GameTest(template = "empty")
    public static void itemsRegisteredWithOriginalTexturesAndStacks(GameTestHelper helper) {
        for (String name : NEW_ITEMS) {
            Item item = BuiltInRegistries.ITEM.get(id(name));
            if (item == Items.AIR || item != MedRegistration.item(name)) {
                helper.fail("Missing medicine item hbm:" + name); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail("hbm:" + name + " uses translation key " + item.getDescriptionId()); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("hbm:" + name + " stacks to " + new ItemStack(item).getMaxStackSize()
                        + " instead of the original 64"); return;
            }
            String model = readResource("/assets/hbm/models/item/" + name + ".json");
            if (model == null || !model.contains("\"hbm:item/" + name + "\"")) {
                helper.fail("Missing generated model for hbm:" + name); return;
            }
            byte[] header = readHeader("/assets/hbm/textures/item/" + name + ".png");
            if (header == null || !java.util.Arrays.equals(header, PNG_SIGNATURE)) {
                helper.fail("Missing original texture for hbm:" + name); return;
            }
        }
        if (new ItemStack(MedRegistration.SYRINGE_AWESOME.get()).getRarity() != Rarity.UNCOMMON
                || new ItemStack(MedRegistration.SYRINGE_POISON.get()).getRarity() != Rarity.COMMON) {
            helper.fail("Syringe rarities do not keep the original uncommon/common split"); return;
        }
        for (String reused : new String[]{"syringe_empty", "syringe_metal_empty", "med_ipecac", "med_ptsd"}) {
            if (BuiltInRegistries.ITEM.get(id(reused)) == Items.AIR) {
                helper.fail("Reused earlier-slice item hbm:" + reused + " is missing"); return;
            }
        }
        if (BuiltInRegistries.ITEM.get(id("syringe_mkunicorn")) != Items.AIR) {
            helper.fail("syringe_mkunicorn needs the unported contagion system and must stay absent"); return;
        }
        // Effects: estradiol beneficial 0xEB2C2C, taint harmful 0x800080, potionsickness beneficial 0xFF8080.
        Object[][] effectTable = {
                {"estradiol", MobEffectCategory.BENEFICIAL, 0xEB2C2C},
                {"taint", MobEffectCategory.HARMFUL, 0x800080},
                {"potionsickness", MobEffectCategory.BENEFICIAL, 0xFF8080}};
        for (Object[] row : effectTable) {
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id((String) row[0]));
            if (effect.getCategory() != row[1] || effect.getColor() != (int) row[2]) {
                helper.fail("Effect hbm:" + row[0] + " lost its original category or colour"); return;
            }
        }
        MobEffect taint = MedRegistration.TAINT_EFFECT.get();
        if (!taint.isDurationEffectTick(2, 0) || taint.isDurationEffectTick(3, 0)) {
            helper.fail("Taint effect must tick on even remaining durations like the original isReady"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pillHerbalRemovesExactly100RadAndAppliesSideEffects(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(player, 1000F);
        ItemStack stack = usePill(helper, player, MedRegistration.PILL_HERBAL.get());
        if (stack == null) return;
        if (!effectIs(player, MobEffects.CONFUSION, 200, 0)
                || !effectIs(player, MobEffects.WEAKNESS, 12000, 2)
                || !effectIs(player, MobEffects.DIG_SLOWDOWN, 12000, 2)
                || !effectIs(player, MobEffects.POISON, 100, 2)
                || !effectIs(player, MedRegistration.POTION_SICKNESS_EFFECT.get(), 12000, 0)) {
            helper.fail("Herbal paste did not apply the original side-effect table"); return;
        }
        if (Math.abs(EntityRadiation.getRadiation(player) - 900F) > 1.0E-4F) {
            helper.fail("Herbal paste left radiation at " + EntityRadiation.getRadiation(player)
                    + " instead of 900 (1000 - 100)"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pillRedAppliesEstradiolForOneHour(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = usePill(helper, player, MedRegistration.PILL_RED.get());
        if (stack == null) return;
        MobEffectInstance effect = player.getEffect(MedRegistration.ESTRADIOL_EFFECT.get());
        if (effect == null || effect.getDuration() != 72000 || effect.getAmplifier() != 0
                || !effect.isAmbient()) {
            helper.fail("Red pill did not apply ambient estradiol 72000/0"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void medBagFullHealsAndRemovesTheOriginalEffects(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setHealth(5F);
        for (MobEffect effect : new MobEffect[]{
                MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN, MobEffects.HUNGER,
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON, MobEffects.WEAKNESS, MobEffects.WITHER,
                RadiationRegistration.RADIATION_EFFECT.get()}) {
            player.addEffect(new MobEffectInstance(effect, 200, 0));
        }
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        ItemStack stack = new ItemStack(MedRegistration.MED_BAG.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getHealth() != player.getMaxHealth()) {
            helper.fail("First aid kit healed to " + player.getHealth() + " instead of full health"); return;
        }
        for (MobEffect effect : new MobEffect[]{
                MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN, MobEffects.HUNGER,
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON, MobEffects.WEAKNESS, MobEffects.WITHER,
                RadiationRegistration.RADIATION_EFFECT.get()}) {
            if (player.hasEffect(effect)) {
                helper.fail("First aid kit left " + effect.getDescriptionId() + " active"); return;
            }
        }
        if (!player.hasEffect(MobEffects.REGENERATION) || !stack.isEmpty()) {
            helper.fail("First aid kit removed a positive effect or was not consumed"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void metalSyringesHealEffectAndReturnEmpty(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setHealth(10F);
        ItemStack stimpak = new ItemStack(MedRegistration.SYRINGE_METAL_STIMPAK.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stimpak);
        InteractionResultHolder<ItemStack> used = stimpak.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getHealth() != 15F || used.getObject().getCount() != 1
                || !used.getObject().is(MedRegistration.SYRINGE_METAL_STIMPAK.get())
                || inventoryCount(player, "syringe_metal_empty") != 1) {
            helper.fail("Stimpak did not heal 5, spend one and return one metal syringe"); return;
        }
        ItemStack last = new ItemStack(MedRegistration.SYRINGE_METAL_STIMPAK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, last);
        InteractionResultHolder<ItemStack> emptied = last.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getHealth() != 20F || !emptied.getObject().is(MedRegistration.existingItem("syringe_metal_empty"))) {
            helper.fail("Last stimpak did not return the empty syringe as the hand stack"); return;
        }
        if (!useSyringe(helper, player, MedRegistration.SYRINGE_METAL_MEDX.get())
                || !effectIs(player, MobEffects.DAMAGE_RESISTANCE, 4800, 2)) {
            helper.fail("Med-X did not apply resistance 4800/2"); return;
        }
        player.removeAllEffects();
        if (!useSyringe(helper, player, MedRegistration.SYRINGE_METAL_PSYCHO.get())
                || !effectIs(player, MobEffects.DAMAGE_RESISTANCE, 2400, 0)
                || !effectIs(player, MobEffects.DAMAGE_BOOST, 2400, 0)) {
            helper.fail("Psycho did not apply resistance and strength 2400/0"); return;
        }
        player.removeAllEffects();
        player.setHealth(5F);
        if (!useSyringe(helper, player, MedRegistration.SYRINGE_METAL_SUPER.get())
                || player.getHealth() != 20F || !effectIs(player, MobEffects.MOVEMENT_SLOWDOWN, 200, 0)) {
            helper.fail("Super stimpak did not heal 25 (capped) with slowness 200/0"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void metalSyringeOnAnotherEntityEffectsTheTarget(GameTestHelper helper) {
        Player attacker = helper.makeMockSurvivalPlayer();
        Player target = helper.makeMockSurvivalPlayer();
        target.setHealth(10F);
        ItemStack stack = new ItemStack(MedRegistration.SYRINGE_METAL_STIMPAK.get());
        attacker.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().hurtEnemy(stack, target, attacker);
        if (target.getHealth() != 15F || !stack.isEmpty() || inventoryCount(attacker, "syringe_metal_empty") != 1) {
            helper.fail("Stimpak hit did not heal the target, spend the syringe and return an empty"); return;
        }
        ItemStack medx = new ItemStack(MedRegistration.SYRINGE_METAL_MEDX.get());
        attacker.setItemInHand(InteractionHand.MAIN_HAND, medx);
        medx.getItem().hurtEnemy(medx, target, attacker);
        if (!effectIs(target, MobEffects.DAMAGE_RESISTANCE, 4800, 2) || !medx.isEmpty()) {
            helper.fail("Med-X hit did not apply resistance 4800/2 to the target"); return;
        }
        attacker.discard();
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void simpleSyringesClearBoostAndKill(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        if (!useSyringe(helper, player, MedRegistration.SYRINGE_ANTIDOTE.get())
                || player.getActiveEffects().iterator().hasNext()
                || inventoryCount(player, "syringe_empty") != 1) {
            helper.fail("Antidote did not clear all effects and return an empty syringe"); return;
        }
        // Fresh players per syringe: putting the next syringe in hand replaces the hand slot,
        // which is where the previous empty syringe landed in the mock inventory.
        Player awesomePlayer = helper.makeMockSurvivalPlayer();
        if (!useSyringe(helper, awesomePlayer, MedRegistration.SYRINGE_AWESOME.get())) return;
        Object[][] awesome = {
                {MobEffects.REGENERATION, 1000, 9}, {MobEffects.DAMAGE_RESISTANCE, 1000, 9},
                {MobEffects.FIRE_RESISTANCE, 1000, 0}, {MobEffects.DAMAGE_BOOST, 1000, 24},
                {MobEffects.DIG_SPEED, 1000, 9}, {MobEffects.MOVEMENT_SPEED, 1000, 6},
                {MobEffects.JUMP, 1000, 9}, {MobEffects.HEALTH_BOOST, 1000, 9},
                {MobEffects.ABSORPTION, 1000, 4}, {MobEffects.CONFUSION, 100, 4}};
        for (Object[] row : awesome) {
            if (!effectIs(awesomePlayer, (MobEffect) row[0], (int) row[1], (int) row[2])) {
                helper.fail("Awesome syringe missed " + ((MobEffect) row[0]).getDescriptionId()
                        + " " + row[1] + "/" + row[2]); return;
            }
        }
        MobEffectInstance radx = awesomePlayer.getEffect(MedRegistration.radxEffect());
        if (radx == null || radx.getDuration() != 1000 || radx.getAmplifier() != 9
                || inventoryCount(awesomePlayer, "syringe_empty") != 1) {
            helper.fail("Awesome syringe radx is "
                    + (radx == null ? "missing" : radx.getDuration() + "/" + radx.getAmplifier())
                    + " and syringe_empty count is " + inventoryCount(awesomePlayer, "syringe_empty")); return;
        }
        Player poisonPlayer = helper.makeMockSurvivalPlayer();
        ItemStack poison = new ItemStack(MedRegistration.SYRINGE_POISON.get());
        poisonPlayer.setItemInHand(InteractionHand.MAIN_HAND, poison);
        poison.getItem().use(poisonPlayer.level(), poisonPlayer, InteractionHand.MAIN_HAND);
        if (!poison.isEmpty() || !(poisonPlayer.getHealth() <= 0F || poisonPlayer.isDeadOrDying())
                || inventoryCount(poisonPlayer, "syringe_empty") != 1) {
            helper.fail("Poison syringe did not deal lethal 30 damage, spend and return empty; health "
                    + poisonPlayer.getHealth() + ", syringe_empty "
                    + inventoryCount(poisonPlayer, "syringe_empty")); return;
        }
        player.discard();
        awesomePlayer.discard();
        poisonPlayer.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void taintSyringeAppliesTaintAndReturnsBothEmpties(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        if (!useSyringe(helper, player, MedRegistration.SYRINGE_TAINT.get())
                || !effectIs(player, MedRegistration.TAINT_EFFECT.get(), 1200, 0)
                || !effectIs(player, MobEffects.CONFUSION, 100, 0)
                || inventoryCount(player, "syringe_metal_empty") != 1
                || inventoryCount(player, "bottle2_empty") != 1) {
            helper.fail("Taint syringe did not apply taint 1200/0 plus nausea 100/0 with both returns"); return;
        }
        Player target = helper.makeMockSurvivalPlayer();
        Player attacker = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(MedRegistration.SYRINGE_TAINT.get());
        attacker.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().hurtEnemy(stack, target, attacker);
        MobEffectInstance taint = target.getEffect(MedRegistration.TAINT_EFFECT.get());
        if (taint == null || taint.getDuration() != 1200 || taint.getAmplifier() != 0 || !stack.isEmpty()
                || inventoryCount(attacker, "syringe_metal_empty") != 1
                || inventoryCount(attacker, "bottle2_empty") != 1) {
            helper.fail("Taint hit: effect is "
                    + (taint == null ? "missing" : taint.getDuration() + "/" + taint.getAmplifier())
                    + ", stack empty " + stack.isEmpty()
                    + ", metal_empty " + inventoryCount(attacker, "syringe_metal_empty")
                    + ", bottle2_empty " + inventoryCount(attacker, "bottle2_empty")); return;
        }
        player.discard();
        attacker.discard();
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ivBloodDonationAndTransfusion(GameTestHelper helper) {
        Player donor = helper.makeMockSurvivalPlayer();
        ItemStack empty = new ItemStack(MedRegistration.IV_EMPTY.get());
        donor.setItemInHand(InteractionHand.MAIN_HAND, empty);
        empty.getItem().use(donor.level(), donor, InteractionHand.MAIN_HAND);
        if (donor.getHealth() != 15F || !empty.isEmpty() || inventoryCount(donor, "iv_blood") != 1) {
            helper.fail("IV donation did not drain 5 health into a blood bag"); return;
        }
        ItemStack blood = new ItemStack(MedRegistration.IV_BLOOD.get());
        donor.setItemInHand(InteractionHand.MAIN_HAND, blood);
        blood.getItem().use(donor.level(), donor, InteractionHand.MAIN_HAND);
        if (donor.getHealth() != 20F || !blood.isEmpty() || inventoryCount(donor, "iv_empty") != 1) {
            helper.fail("Blood bag did not heal 5 (capped) and return an empty IV bag"); return;
        }
        Player low = helper.makeMockSurvivalPlayer();
        low.setHealth(5F);
        ItemStack lethal = new ItemStack(MedRegistration.IV_EMPTY.get());
        low.setItemInHand(InteractionHand.MAIN_HAND, lethal);
        lethal.getItem().use(low.level(), low, InteractionHand.MAIN_HAND);
        // The filled bag enters the inventory before the lethal drain (proven above); the death
        // itself then clears the mock inventory, so only health, death and consumption are left
        // to assert here.
        if (low.getHealth() > 0F || !low.isDeadOrDying() || !lethal.isEmpty()) {
            helper.fail("Donating at 5 health: health " + low.getHealth() + ", deadOrDying "
                    + low.isDeadOrDying() + ", stack empty " + lethal.isEmpty()); return;
        }
        donor.discard();
        low.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ivExperienceDrainAndRestore(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        setTotalExperience(player, 85);
        ItemStack poor = new ItemStack(MedRegistration.IV_XP_EMPTY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, poor);
        poor.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (poor.isEmpty() || player.totalExperience != 85 || inventoryCount(player, "iv_xp") != 0) {
            helper.fail("XP drain with 85 total spent the bag or changed experience"); return;
        }
        setTotalExperience(player, 170);
        ItemStack drain = new ItemStack(MedRegistration.IV_XP_EMPTY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, drain);
        drain.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (!drain.isEmpty() || player.totalExperience != 70 || inventoryCount(player, "iv_xp") != 1) {
            helper.fail("XP drain: total " + player.totalExperience + ", level " + player.experienceLevel
                    + ", progress " + player.experienceProgress + ", iv_xp "
                    + inventoryCount(player, "iv_xp")); return;
        }
        Player fresh = helper.makeMockSurvivalPlayer();
        ItemStack xp = new ItemStack(MedRegistration.IV_XP.get());
        fresh.setItemInHand(InteractionHand.MAIN_HAND, xp);
        xp.getItem().use(fresh.level(), fresh, InteractionHand.MAIN_HAND);
        if (!xp.isEmpty() || fresh.totalExperience != 100 || inventoryCount(fresh, "iv_xp_empty") != 1) {
            helper.fail("XP bag did not restore exactly 100 experience"); return;
        }
        player.discard();
        fresh.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ipecacAndPtsdKeepFoodSliceBehaviour(GameTestHelper helper) {
        for (String name : new String[]{"med_ipecac", "med_ptsd"}) {
            Item item = BuiltInRegistries.ITEM.get(id(name));
            if (item != FoodRegistration.item(name)) {
                helper.fail("hbm:" + name + " is not the reused food-slice item"); return;
            }
        }
        Player player = helper.makeMockSurvivalPlayer();
        player.getFoodData().setFoodLevel(10);
        ItemStack stack = new ItemStack(FoodRegistration.item("med_ipecac"));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        stack.finishUsingItem(player.level(), player);
        if (!stack.isEmpty() || !effectIs(player, MobEffects.HUNGER, 50, 49)) {
            helper.fail("Ipecac did not consume one item with hunger 50/49"); return;
        }
        player.discard();
        helper.succeed();
    }

    private static ItemStack usePill(GameTestHelper helper, Player player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getUseItemRemainingTicks() != 10) {
            helper.fail("hbm:" + BuiltInRegistries.ITEM.getKey(item).getPath() + " use duration is "
                    + player.getUseItemRemainingTicks() + " instead of 10"); return null;
        }
        stack.finishUsingItem(player.level(), player);
        if (!stack.isEmpty()) {
            helper.fail("hbm:" + BuiltInRegistries.ITEM.getKey(item).getPath() + " was not consumed"); return null;
        }
        return stack;
    }

    private static boolean useSyringe(GameTestHelper helper, Player player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (!stack.isEmpty() && !stack.is(MedRegistration.existingItem("syringe_metal_empty"))) {
            helper.fail("hbm:" + BuiltInRegistries.ITEM.getKey(item).getPath() + " was not spent");
            return false;
        }
        return true;
    }

    private static boolean effectIs(Player player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance active = player.getEffect(effect);
        return active != null && active.getDuration() == duration && active.getAmplifier() == amplifier;
    }

    private static int inventoryCount(Player player, String itemPath) {
        Item item = MedRegistration.existingItem(itemPath);
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void setTotalExperience(Player player, int total) {
        player.experienceLevel = 0;
        player.experienceProgress = 0F;
        player.totalExperience = 0;
        IvItem.addExperienceSilent(player, total);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static String readResource(String path) {
        try (InputStream stream = MedGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return null;
        }
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = MedGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    private MedGameTests() { }
}
