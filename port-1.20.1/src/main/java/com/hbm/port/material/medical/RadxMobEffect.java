package com.hbm.port.material.medical;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Port of {@code HbmPotion.radx} (color {@code 0xBB4B00}, not a bad effect). The original potion
 * had no {@code performEffect} branch at all: it survived purely as a marker that
 * {@code HazmatRegistry.getResistance} read as a flat {@code +0.2} radiation resistance.
 *
 * <p>The port keeps the same marker effect; the resistance is added in
 * {@link com.hbm.port.material.hazmat.HazmatProtection#getRadiationResistance(net.minecraft.world.entity.player.Player)}
 * with {@link MedicalRegistration#RADX_RESISTANCE}.</p>
 */
public class RadxMobEffect extends MobEffect {
    public static final int COLOR = 0xBB4B00;

    public RadxMobEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}
