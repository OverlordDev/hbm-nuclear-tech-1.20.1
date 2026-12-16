package com.hbm.port.item.armorfood;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemTemFlakes}: food 0 / 0, always edible, stack 64, healing 2 health on eat.
 * The three original metadata tiers are flattened to {@code tem_flakes}, {@code tem_flakes_1}
 * and {@code tem_flakes_2} with their original desc lines (meta 0 discount, meta 1 normal,
 * meta 2 expensive).
 */
public class TemFlakesItem extends Item {
    private final int tier;

    public TemFlakesItem(int tier) {
        super(new Item.Properties().stacksTo(64).food(new FoodProperties.Builder()
                .nutrition(0).saturationMod(0F).alwaysEat().build()));
        this.tier = tier;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof Player player && !level.isClientSide) player.heal(2F);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(switch (tier) {
            case 0 -> "Heals 2HP DISCOUNT FOOD OF TEM!!!";
            case 1 -> "Heals 2HP food of tem";
            default -> "Heals food of tem (expensiv)";
        }));
    }
}
