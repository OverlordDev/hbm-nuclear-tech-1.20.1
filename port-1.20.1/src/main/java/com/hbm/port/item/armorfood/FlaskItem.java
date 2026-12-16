package com.hbm.port.item.armorfood;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemFlask}/{@code EnumInfusion.SHIELD}, flattened to
 * {@code flask_infusion_shield}: 32-tick drink consumable, stack 64, consumed on finish. The
 * original added 5 shield (capped at 100) to the unported {@code HbmPlayerProps.shield}
 * property; the shield system has no port counterpart yet, so consumption and the use action
 * are kept and the shield grant is a documented no-op.
 */
public class FlaskItem extends Item {
    public FlaskItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            if (!level.isClientSide) stack.shrink(1);
        }
        return stack;
    }
}
