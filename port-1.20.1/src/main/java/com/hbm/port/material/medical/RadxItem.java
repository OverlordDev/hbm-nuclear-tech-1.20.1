package com.hbm.port.material.medical;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.radx}, an {@code ItemPill(0)}. {@code ItemPill.onFoodEaten} added
 * {@code HbmPotion.radx} for {@code 3 * 60 * 20} ticks at amplifier 0; the effect itself is
 * {@link RadxMobEffect}, whose resistance is read by the hazmat resistance sum.
 */
public class RadxItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MedicalRegistration.RADX_EFFECT.get(), MedicalRegistration.RADX_TICKS, 0));
            }
            stack.shrink(1);
        }
        return stack;
    }
}
