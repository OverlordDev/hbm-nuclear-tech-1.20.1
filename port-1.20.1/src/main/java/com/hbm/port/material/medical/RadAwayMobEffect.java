package com.hbm.port.material.medical;

import com.hbm.port.radiation.EntityRadiation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port of {@code HbmPotion.radaway} (color {@code 0xBB4B00}, not a bad effect).
 * {@code HbmPotion.performEffect} called {@code HbmLivingProps.incrementRadiation(entity,
 * -(level + 1))} and {@code isReady} always returned true, so the effect removes
 * {@code amplifier + 1} RAD every tick. {@code EntityRadiation.incrementRadiation} keeps the
 * original floor at zero.
 */
public class RadAwayMobEffect extends MobEffect {
    public static final int COLOR = 0xBB4B00;

    public RadAwayMobEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        EntityRadiation.incrementRadiation(entity, -(amplifier + 1F));
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
