package com.hbm.port.item.armorfood;

import com.hbm.port.pollution.LeadDamageSource;
import com.hbm.port.pollution.Pollution2Registration;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemAppleSchrabidium}: {@code apple_lead} (food 5 / 0) and
 * {@code apple_schrabidium} (food 20 / 100), both always edible, stack 64, with the original
 * three metadata tiers flattened to the unsuffixed, {@code _1} (ingot) and {@code _2} (block)
 * items. Rarity is uncommon / rare / epic and tier 2 has the enchantment glint. Effects match
 * {@code onFoodEaten}: lead apples apply the ported {@code hbm:lead} effect (15 s / II,
 * 60 s / IV) or 500 lead damage on tier 2; schrabidium apples apply their exact vanilla
 * effect lists (tier 2 durations are {@code Integer.MAX_VALUE}).
 */
public class AppleItem extends Item {
    public static final int MAX_DURATION = Integer.MAX_VALUE;
    private final boolean lead;
    private final int tier;

    public AppleItem(boolean lead, int tier) {
        super(new Item.Properties().stacksTo(64)
                .rarity(switch (tier) { case 0 -> Rarity.UNCOMMON; case 1 -> Rarity.RARE; default -> Rarity.EPIC; })
                .food(food(lead)));
        this.lead = lead;
        this.tier = tier;
    }

    private static FoodProperties food(boolean lead) {
        return new FoodProperties.Builder()
                .nutrition(lead ? 5 : 20)
                .saturationMod(lead ? 0F : 100F)
                .alwaysEat().build();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier == 2;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!(entity instanceof Player player) || level.isClientSide) return result;
        if (lead) {
            if (tier == 0) {
                player.addEffect(new MobEffectInstance(Pollution2Registration.leadEffect(), 15 * 20, 2));
            } else if (tier == 1) {
                player.addEffect(new MobEffectInstance(Pollution2Registration.leadEffect(), 60 * 20, 4));
            } else {
                player.hurt(LeadDamageSource.of(level), 500F);
            }
        } else {
            if (tier == 0) {
                add(player, MobEffects.REGENERATION, 600, 4);
                add(player, MobEffects.DAMAGE_RESISTANCE, 6000, 0);
                add(player, MobEffects.FIRE_RESISTANCE, 6000, 0);
            } else if (tier == 1) {
                add(player, MobEffects.REGENERATION, 1200, 4);
                add(player, MobEffects.DAMAGE_RESISTANCE, 1200, 4);
                add(player, MobEffects.FIRE_RESISTANCE, 1200, 0);
                add(player, MobEffects.DAMAGE_BOOST, 1200, 4);
                add(player, MobEffects.DIG_SPEED, 1200, 2);
                add(player, MobEffects.MOVEMENT_SPEED, 1200, 2);
                add(player, MobEffects.JUMP, 1200, 4);
                add(player, MobEffects.HEALTH_BOOST, 1200, 9);
                add(player, MobEffects.ABSORPTION, 1200, 4);
                add(player, MobEffects.SATURATION, 1200, 9);
            } else {
                add(player, MobEffects.REGENERATION, MAX_DURATION, 4);
                add(player, MobEffects.DAMAGE_RESISTANCE, MAX_DURATION, 1);
                add(player, MobEffects.FIRE_RESISTANCE, MAX_DURATION, 0);
                add(player, MobEffects.DAMAGE_BOOST, MAX_DURATION, 9);
                add(player, MobEffects.DIG_SPEED, MAX_DURATION, 4);
                add(player, MobEffects.MOVEMENT_SPEED, MAX_DURATION, 3);
                add(player, MobEffects.JUMP, MAX_DURATION, 4);
                add(player, MobEffects.HEALTH_BOOST, MAX_DURATION, 24);
                add(player, MobEffects.ABSORPTION, MAX_DURATION, 14);
                add(player, MobEffects.SATURATION, MAX_DURATION, 99);
            }
        }
        return result;
    }

    private static void add(Player player, net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, duration, amplifier));
    }
}
