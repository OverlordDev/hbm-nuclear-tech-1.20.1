package com.hbm.port.item.med;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port of {@code HbmPotion.taint} (harmful, color 0x800080). The original {@code isReady} fired
 * every second tick and {@code performEffect} dealt {@code amplifier + 1} absolute bypass-armor
 * taint damage with a 1-in-40 chance. The optional ground-trail blocks behind a default-off
 * config flag need the unported taint block and are skipped.
 */
public class TaintMobEffect extends MobEffect {
    public TaintMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x800080);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        if (entity.level().random.nextInt(40) == 0) {
            entity.hurt(MedDamage.taint(entity.level(), entity), amplifier + 1F);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 2 == 0;
    }
}
