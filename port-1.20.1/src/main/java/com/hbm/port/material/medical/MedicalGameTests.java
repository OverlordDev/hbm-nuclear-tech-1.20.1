package com.hbm.port.material.medical;

import com.hbm.port.HbmPort;
import com.hbm.port.material.hazmat.HazmatProtection;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the radiation medical consumables: registration and stack sizes, the exact
 * gradual RAD removal of the three radaway items, duration stacking on repeated use, the radx
 * effect and its +0.2 resistance, the pill_iodine effect removal, the one expressible original
 * recipe and the absence of the skipped items/recipes.
 *
 * <p>The radaway items apply {@code hbm:radaway} exactly like the original
 * {@code HbmPotion.radaway}; because {@code isDurationEffectTick} is always true the effect
 * performs one removal per tick, so the tests tick the effect the same number of times as its
 * duration. The item use itself is driven through {@link Item#use} and
 * {@link ItemStack#finishUsingItem} on a mock player.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MedicalGameTests {
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void itemsAndEffectsRegistered(GameTestHelper helper) {
        for (String name : new String[]{"radaway", "radaway_strong", "radaway_flush", "radx", "pill_iodine"}) {
            Item item = BuiltInRegistries.ITEM.get(id(name));
            if (item == Items.AIR) {
                helper.fail("Missing medical item hbm:" + name);
                return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail("Medical item hbm:" + name + " uses the translation key " + item.getDescriptionId());
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Medical item hbm:" + name + " no longer stacks to 64");
                return;
            }
        }

        MobEffect radaway = BuiltInRegistries.MOB_EFFECT.get(id("radaway"));
        MobEffect radx = BuiltInRegistries.MOB_EFFECT.get(id("radx"));
        if (radaway != MedicalRegistration.RADAWAY_EFFECT.get() || radx != MedicalRegistration.RADX_EFFECT.get()) {
            helper.fail("The radaway/radx mob effects are not registered under their original ids");
            return;
        }
        for (MobEffect effect : new MobEffect[]{radaway, radx}) {
            if (effect.getCategory() != MobEffectCategory.BENEFICIAL || effect.getColor() != 0xBB4B00) {
                helper.fail("Medical effect lost its original beneficial category or 0xBB4B00 colour");
                return;
            }
        }
        if (!MedicalRegistration.RADAWAY_EFFECT.get().isDurationEffectTick(1, 0)) {
            helper.fail("The ported radaway effect must perform its removal every tick");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radawayRemoves140AndFloorsAtZero(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(player, 1000F);
        if (!useRadaway(helper, player, MedicalRegistration.RADAWAY.get(), MedicalRegistration.RADAWAY_TICKS)) return;
        tickRadaway(player, MedicalRegistration.RADAWAY_TICKS);
        if (!close(EntityRadiation.getRadiation(player), 860F)) {
            helper.fail("Radaway removed " + (1000F - EntityRadiation.getRadiation(player))
                    + " RAD instead of 140"); return;
        }

        Player lowDose = helper.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(lowDose, 100F);
        if (!useRadaway(helper, lowDose, MedicalRegistration.RADAWAY.get(), MedicalRegistration.RADAWAY_TICKS)) return;
        tickRadaway(lowDose, MedicalRegistration.RADAWAY_TICKS);
        if (EntityRadiation.getRadiation(lowDose) != 0F) {
            helper.fail("Radaway pushed the radiation dose below zero: "
                    + EntityRadiation.getRadiation(lowDose)); return;
        }
        player.discard();
        lowDose.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radawayStrongAndFlushRemoveExactAmounts(GameTestHelper helper) {
        Player strong = helper.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(strong, 1000F);
        if (!useRadaway(helper, strong, MedicalRegistration.RADAWAY_STRONG.get(), MedicalRegistration.RADAWAY_STRONG_TICKS)) return;
        tickRadaway(strong, MedicalRegistration.RADAWAY_STRONG_TICKS);
        if (!close(EntityRadiation.getRadiation(strong), 650F)) {
            helper.fail("Strong RadAway removed " + (1000F - EntityRadiation.getRadiation(strong))
                    + " RAD instead of 350"); return;
        }

        Player flush = helper.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(flush, 1000F);
        if (!useRadaway(helper, flush, MedicalRegistration.RADAWAY_FLUSH.get(), MedicalRegistration.RADAWAY_FLUSH_TICKS)) return;
        tickRadaway(flush, MedicalRegistration.RADAWAY_FLUSH_TICKS);
        if (!close(EntityRadiation.getRadiation(flush), 500F)) {
            helper.fail("Elite RadAway removed " + (1000F - EntityRadiation.getRadiation(flush))
                    + " RAD instead of 500"); return;
        }
        strong.discard();
        flush.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void repeatedRadawayUseExtendsTheEffectDuration(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(player, 1000F);
        if (!useRadaway(helper, player, MedicalRegistration.RADAWAY.get(), MedicalRegistration.RADAWAY_TICKS)) return;

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MedicalRegistration.RADAWAY.get()));
        player.getMainHandItem().getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        MobEffectInstance stacked = player.getEffect(MedicalRegistration.RADAWAY_EFFECT.get());
        if (stacked == null || stacked.getDuration() != 2 * MedicalRegistration.RADAWAY_TICKS) {
            helper.fail("A second RadAway did not add its 140 ticks to the active effect, duration is "
                    + (stacked == null ? "missing" : stacked.getDuration())); return;
        }
        tickRadaway(player, 2 * MedicalRegistration.RADAWAY_TICKS);
        if (!close(EntityRadiation.getRadiation(player), 720F)) {
            helper.fail("Two stacked RadAway doses removed " + (1000F - EntityRadiation.getRadiation(player))
                    + " RAD instead of 280"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radxAppliesOriginalEffectAndResistance(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(MedicalRegistration.RADX.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getUseItemRemainingTicks() != 10) {
            helper.fail("Rad-X use duration is " + player.getUseItemRemainingTicks() + " instead of 10"); return;
        }
        stack.finishUsingItem(player.level(), player);

        MobEffectInstance effect = player.getEffect(MedicalRegistration.RADX_EFFECT.get());
        if (effect == null) {
            helper.fail("Rad-X did not apply its effect"); return;
        }
        if (effect.getDuration() != MedicalRegistration.RADX_TICKS || effect.getAmplifier() != 0) {
            helper.fail("Rad-X applied duration " + effect.getDuration() + " amplifier "
                    + effect.getAmplifier() + " instead of 3600/0"); return;
        }
        if (!stack.isEmpty()) {
            helper.fail("Rad-X was not consumed"); return;
        }
        double resistance = HazmatProtection.getRadiationResistance(player);
        if (Math.abs(resistance - 0.2D) > 1.0E-9D) {
            helper.fail("Rad-X resistance is " + resistance + " instead of the original 0.2"); return;
        }
        float mod = RadiationContamination.calculateRadiationMod(player);
        if (Math.abs(mod - (float) Math.pow(10D, -0.2D)) > 1.0E-6F) {
            helper.fail("Rad-X radiation modifier is " + mod + " instead of 10^-0.2"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pillIodineRemovesTheOriginalNegativeEffects(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        for (MobEffect effect : new MobEffect[]{
                MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN,
                MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON,
                MobEffects.WEAKNESS, MobEffects.WITHER}) {
            player.addEffect(new MobEffectInstance(effect, 200, 0));
        }
        player.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));

        ItemStack stack = new ItemStack(MedicalRegistration.PILL_IODINE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getUseItemRemainingTicks() != 10) {
            helper.fail("Iodine Pill use duration is " + player.getUseItemRemainingTicks() + " instead of 10"); return;
        }
        stack.finishUsingItem(player.level(), player);

        for (MobEffect effect : new MobEffect[]{
                MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN,
                MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON,
                MobEffects.WEAKNESS, MobEffects.WITHER, RadiationRegistration.RADIATION_EFFECT.get()}) {
            if (player.hasEffect(effect)) {
                helper.fail("Iodine Pill left " + effect.getDescriptionId() + " active"); return;
            }
        }
        if (!player.hasEffect(MobEffects.REGENERATION)) {
            helper.fail("Iodine Pill removed a positive effect"); return;
        }
        if (!stack.isEmpty()) {
            helper.fail("Iodine Pill was not consumed"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radxRecipeKeepsOriginalIngredientsAndCount(GameTestHelper helper) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id("radx")).orElse(null);
        if (!(recipe instanceof CraftingRecipe crafting)) {
            helper.fail("Missing the original radx crafting recipe"); return;
        }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (result.getItem() != MedicalRegistration.RADX.get() || result.getCount() != 1) {
            helper.fail("Radx recipe returns " + result + " instead of 1x hbm:radx"); return;
        }
        if (recipe.getIngredients().size() != 3) {
            helper.fail("Radx recipe has " + recipe.getIngredients().size()
                    + " ingredients instead of two coal dust and one fluorite dust"); return;
        }
        int coal = 0;
        int fluorite = 0;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.test(new ItemStack(HbmPort.POWDER_COAL.get()))) coal++;
            else if (ingredient.test(new ItemStack(HbmPort.FLUORITE.get()))) fluorite++;
            else {
                helper.fail("Unexpected ingredient in the radx recipe"); return;
            }
        }
        if (coal != 2 || fluorite != 1) {
            helper.fail("Radx recipe uses " + coal + " coal dust and " + fluorite
                    + " fluorite dust instead of 2/1"); return;
        }

        TransientCraftingContainer grid = grid();
        grid.setItem(0, new ItemStack(HbmPort.POWDER_COAL.get()));
        grid.setItem(1, new ItemStack(HbmPort.POWDER_COAL.get()));
        grid.setItem(2, new ItemStack(HbmPort.FLUORITE.get()));
        if (!crafting.matches(grid, helper.getLevel())) {
            helper.fail("Radx recipe does not match the original shapeless grid"); return;
        }
        if (crafting.assemble(grid, helper.getLevel().registryAccess()).getCount() != 1) {
            helper.fail("Radx assembly changed the original result count"); return;
        }

        TransientCraftingContainer wrong = grid();
        wrong.setItem(0, new ItemStack(HbmPort.POWDER_COAL.get()));
        wrong.setItem(1, new ItemStack(HbmPort.FLUORITE.get()));
        wrong.setItem(2, new ItemStack(HbmPort.FLUORITE.get()));
        if (crafting.matches(wrong, helper.getLevel())) {
            helper.fail("Radx recipe accepted one coal dust and two fluorite dust"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedMedicalItemsAndRecipesStayAbsent(GameTestHelper helper) {
        // siox is registered by the loot2 slice (the lung-disease properties it resets are
        // still unported there, following the herbal-paste omission); xanax stays absent.
        for (String name : new String[]{"xanax"}) {
            if (BuiltInRegistries.ITEM.get(id(name)) != Items.AIR) {
                helper.fail("Skipped medical item hbm:" + name + " is registered"); return;
            }
        }
        List<Item> ported = new ArrayList<>();
        ported.add(MedicalRegistration.RADAWAY.get());
        ported.add(MedicalRegistration.RADAWAY_STRONG.get());
        ported.add(MedicalRegistration.RADAWAY_FLUSH.get());
        ported.add(MedicalRegistration.PILL_IODINE.get());
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() != RecipeType.CRAFTING) continue;
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            for (Item item : ported) {
                if (result.is(item)) {
                    helper.fail("Unexpected crafting recipe for a skipped medical recipe: "
                            + recipe.getId()); return;
                }
            }
        }
        helper.succeed();
    }

    private static boolean useRadaway(GameTestHelper helper, Player player, Item item, int duration) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        item.use(player.level(), player, InteractionHand.MAIN_HAND);
        MobEffectInstance effect = player.getEffect(MedicalRegistration.RADAWAY_EFFECT.get());
        if (effect == null) {
            helper.fail("hbm:" + BuiltInRegistries.ITEM.getKey(item).getPath() + " did not apply the radaway effect");
            return false;
        }
        if (effect.getDuration() != duration || effect.getAmplifier() != 0) {
            helper.fail("hbm:" + BuiltInRegistries.ITEM.getKey(item).getPath() + " applied duration "
                    + effect.getDuration() + " amplifier " + effect.getAmplifier() + " instead of " + duration + "/0");
            return false;
        }
        if (!stack.isEmpty()) {
            helper.fail("hbm:" + BuiltInRegistries.ITEM.getKey(item).getPath() + " was not consumed");
            return false;
        }
        return true;
    }

    private static void tickRadaway(Player player, int ticks) {
        MobEffect effect = MedicalRegistration.RADAWAY_EFFECT.get();
        for (int i = 0; i < ticks; i++) effect.applyEffectTick(player, 0);
    }

    private static TransientCraftingContainer grid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        }, 3, 3);
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) <= EPSILON;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private MedicalGameTests() { }
}
