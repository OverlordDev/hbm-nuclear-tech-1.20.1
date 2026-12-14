package com.hbm.port.item.med;

import com.hbm.port.material.medical.PillItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.pill_red}, an {@code ItemPill(0)}. {@code ItemPill.onFoodEaten} added
 * {@code HbmPotion.estradiol} for {@code 60 * 60 * 20} ticks at amplifier 0 with the ambient flag
 * set. The effect's original readers (a reinforced-chestplate bonus and a sword ability) are not
 * ported, so estradiol is a marker effect here.
 */
public class PillRedItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MedRegistration.ESTRADIOL_EFFECT.get(),
                        60 * 60 * 20, 0, true, true));
            }
            stack.shrink(1);
        }
        return stack;
    }
}
