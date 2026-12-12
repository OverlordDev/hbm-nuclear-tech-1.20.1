package com.hbm.port.radiation;

import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port of {@code HbmPotion.radiation}'s per-tick effect. The original was a 1.7.10 {@code Potion}
 * with color {@code 0x84C128}; 1.20.1 registers a {@link MobEffect} instead. Amplifier
 * {@code level} applies {@code (level + 1) * 0.05F} RAD per tick through the same CREATIVE
 * contamination path, matching {@code HbmPotion.performEffect}.
 */
public class RadiationMobEffect extends MobEffect {
    public static final int COLOR = 0x84C128;

    public RadiationMobEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        RadiationContamination.contaminate(entity, ContaminationType.CREATIVE, (amplifier + 1F) * 0.05F);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
