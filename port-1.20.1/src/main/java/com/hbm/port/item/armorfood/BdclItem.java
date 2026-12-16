package com.hbm.port.item.armorfood;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemBDCL} ({@code bdcl}): 40-tick drink-action consumable with no nutrition
 * and no effect. The original {@code onUsingTick} plays {@code player.gulp} every fifth tick
 * while at least ten ticks remain and the original {@code onEaten} plays {@code player.groan}
 * when the 40-tick countdown finishes; both sounds and the consumption are kept. The 1.7.10
 * manual {@code itemInUseCount} acceleration after 24 remaining ticks is a countdown-field
 * trick with no 1.20.1 item-use equivalent, so the use lasts the full 40 ticks.
 */
public class BdclItem extends Item {
    public BdclItem() {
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
        return 40;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!level.isClientSide && entity instanceof Player player
                && remainingUseDuration % 5 == 0 && remainingUseDuration >= 10) {
            HbmSounds.playAt(player, "player.gulp", 1F, 1F);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) return stack;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (!level.isClientSide) HbmSounds.playAt(player, "player.groan", 1F, 1F);
        return stack;
    }
}
