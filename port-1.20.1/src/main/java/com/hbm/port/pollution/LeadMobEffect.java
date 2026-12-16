package com.hbm.port.pollution;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port of {@code HbmPotion.lead}: harmful, color {@code 0x767682}. The original
 * {@code performEffect} dealt {@code amplifier + 1} damage of the absolute, armor-bypassing
 * {@code ModDamageSource.lead} type, and {@code isReady} fired every 60 ticks of remaining
 * duration ({@code k = 60; par1 % k == 0}).
 */
public class LeadMobEffect extends MobEffect {
    public static final int COLOR = 0x767682;

    public LeadMobEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        entity.hurt(LeadDamageSource.of(entity.level()), amplifier + 1F);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 60 == 0;
    }
}
