package com.hbm.port.material.medical;

import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.pill_iodine}, an {@code ItemPill(0)}. {@code ItemPill.onFoodEaten}
 * removed blindness, nausea, mining fatigue, hunger, slowness, poison, weakness, wither and the
 * radiation effect. The original also applied {@code VersatileConfig.applyPotionSickness(player,
 * 5)}; the potion-sickness system is not ported, so the pill has no cooldown here.
 */
public class PillIodineItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                for (MobEffect effect : new MobEffect[]{
                        MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN,
                        MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON,
                        MobEffects.WEAKNESS, MobEffects.WITHER,
                        RadiationRegistration.RADIATION_EFFECT.get()}) {
                    player.removeEffect(effect);
                }
            }
            stack.shrink(1);
        }
        return stack;
    }
}
