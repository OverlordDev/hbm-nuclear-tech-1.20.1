package com.hbm.port.material.medical;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Common behaviour of {@code ItemPill}: the original extended {@code ItemFood} with hunger 0,
 * {@code setAlwaysEdible()} and a 10 tick use duration, so every pill is a timed right-click
 * consumable rather than the instant use of the radaway items.
 */
public abstract class PillItem extends Item {
    protected PillItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    /** {@code ItemPill.getMaxItemUseDuration}. */
    @Override
    public int getUseDuration(ItemStack stack) {
        return 10;
    }
}
