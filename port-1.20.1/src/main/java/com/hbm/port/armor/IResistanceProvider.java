package com.hbm.port.armor;

import net.minecraft.world.damagesource.DamageSource;

/** Port of {@code api.hbm.entity.IResistanceProvider}. */
public interface IResistanceProvider {
    float[] getCurrentDTDR(DamageSource damage, float amount, float pierceDT, float pierce);
    void onDamageDealt(DamageSource damage, float amount);
}
