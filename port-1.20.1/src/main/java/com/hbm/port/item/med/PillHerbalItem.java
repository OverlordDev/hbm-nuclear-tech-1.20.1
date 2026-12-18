package com.hbm.port.item.med;

import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.material.medical.PillItem;
import com.hbm.port.radiation.EntityRadiation;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.pill_herbal}, an {@code ItemPill(0)}.
 * {@code ItemPill.onFoodEaten} removed 100 RAD ({@code incrementRadiation(player, -100F)}) and
 * applied nausea 10s/0, weakness 10min/2, mining fatigue 10min/2, poison 5s/2 and potion
 * sickness 10min/0 with no curative items. It also clears the asbestos counter and caps black
 * lung at one fifth of its maximum. The empty curative list has no 1.20.1 equivalent, so milk
 * still clears the sickness marker.
 */
public class PillHerbalItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                GasExposure.setAsbestos(player, 0);
                GasExposure.setBlackLung(player, Math.min(GasExposure.getBlackLung(player),
                        GasExposure.MAX_BLACKLUNG / 5));
                EntityRadiation.incrementRadiation(player, -100F);
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 10 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10 * 60 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 10 * 60 * 20, 2));
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 5 * 20, 2));
                player.addEffect(new MobEffectInstance(MedRegistration.POTION_SICKNESS_EFFECT.get(), 10 * 60 * 20, 0));
            }
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.hbm.pill_herbal.desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\n")) {
            tooltip.add(Component.literal(line));
        }
    }
}
