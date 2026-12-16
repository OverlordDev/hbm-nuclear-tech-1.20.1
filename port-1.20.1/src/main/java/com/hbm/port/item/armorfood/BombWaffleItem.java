package com.hbm.port.item.armorfood;

import com.hbm.port.machine.turret.Turret2Impacts;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemWaffle(20, false)} ({@code bomb_waffle}): food 20 / 0.6 vanilla modifier,
 * not always edible, and on eat (server) {@code ExplosionNukeSmall.explode(...,
 * PARAMS_MEDIUM)}: the ported {@link Turret2Impacts#miniNuke} 20-block blast, 55-block kill
 * radius and radiation increment.
 */
public class BombWaffleItem extends Item {
    public BombWaffleItem() {
        super(new Item.Properties().stacksTo(64).food(new FoodProperties.Builder()
                .nutrition(20).saturationMod(0.6F).build()));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof Player && !level.isClientSide) {
            Turret2Impacts.miniNuke(level, entity.getX(), entity.getY() + 0.5D, entity.getZ());
        }
        return result;
    }
}
