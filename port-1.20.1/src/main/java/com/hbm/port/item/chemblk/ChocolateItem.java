package com.hbm.port.item.chemblk;

import com.hbm.port.material.medical.PillItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.chocolate}, an {@code ItemPill(0)}: hunger 0, always
 * edible, 10-tick use ({@link PillItem}). {@code ItemPill.onFoodEaten} added
 * Haste, Speed and Jump Boost for {@code 60 * 20} ticks at amplifier 3.
 *
 * <p>The same method also applied potion sickness and a 1-in-25 lethal
 * {@code ModDamageSource.overdose} hit; neither has a port counterpart (no
 * overdose damage source and no potion-sickness system port-side), so both are
 * omitted here and recorded in {@code merge/chemblk1/NOTES.md}.</p>
 */
public class ChocolateItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60 * 20, 3));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 3));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 60 * 20, 3));
            }
            stack.shrink(1);
        }
        return stack;
    }
}
