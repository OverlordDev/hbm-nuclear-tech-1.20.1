package com.hbm.port.item.loot2;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.food.ItemCanteen(3 * 60)} used for {@code canteen_vodka}: max
 * damage 180, one damage point recovered every 20 entity ticks, drinkable only at damage 0,
 * 10 tick drink action. Finishing sets the damage to the full 180 and applies nausea 10s/0 and
 * strength 30s/2. The potion-sickness gate is not ported (default off); the polaroid-11 tooltip
 * branch has no port equivalent and the default line is kept.
 */
public class CanteenItem extends Item {
    public static final int COOLDOWN = 3 * 60;

    public CanteenItem() {
        super(new Item.Properties().stacksTo(1).durability(COOLDOWN));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && stack.getDamageValue() > 0 && entity.tickCount % 20 == 0) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getDamageValue() == 0) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 10;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        stack.setDamageValue(this.getMaxDamage());
        if (entity instanceof Player player && !level.isClientSide) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 10 * 20, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30 * 20, 2));
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Cooldown: 3 minutes"));
        tooltip.add(Component.literal("Nausea I for 10 seconds"));
        tooltip.add(Component.literal("Strength III for 30 seconds"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("Smells like disinfectant, tastes like disinfectant."));
    }
}
