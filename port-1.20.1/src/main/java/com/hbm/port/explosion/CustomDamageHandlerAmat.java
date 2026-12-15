package com.hbm.port.explosion;

import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** {@code CustomDamageHandlerAmat}: radiation contamination scaled by distance and size. */
public class CustomDamageHandlerAmat implements ICustomDamageHandler {
    protected final float radiation;

    public CustomDamageHandlerAmat(float radiation) {
        this.radiation = radiation;
    }

    @Override
    public void handleAttack(ExplosionVNT explosion, Entity entity, double distanceScaled) {
        if (entity instanceof LivingEntity living) {
            RadiationContamination.contaminate(living, ContaminationType.CREATIVE,
                    (float) (radiation * (1D - distanceScaled) * explosion.size));
        }
    }
}
