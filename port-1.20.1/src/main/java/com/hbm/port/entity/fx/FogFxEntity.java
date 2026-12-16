package com.hbm.port.entity.fx;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Port of {@code EntityFogFX}: stationary fog cloud, maxAge at least 400, 0.96 motion damping. */
public class FogFxEntity extends ModFxEntity {
    public FogFxEntity(EntityType<? extends FogFxEntity> type, Level level) {
        super(type, level);
        this.setPos(0D, 0D, 0D);
    }

    public FogFxEntity(EntityType<? extends FogFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz) {
        this(type, level, x, y, z, mx, my, mz, 1F);
    }

    public FogFxEntity(EntityType<? extends FogFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz, float scale) {
        super(type, level, x, y, z, 0D, 0D, 0D);
        this.initCloudMotion(mx, my, mz, scale);
    }

    @Override
    public void tick() {
        this.basePositions();
        if (this.maxAge < 400) this.maxAge = 400;
        this.particleAge++;
        if (this.particleAge >= this.maxAge) {
            this.discard();
            return;
        }
        var motion = this.getDeltaMovement().scale(0.9599999785423279D);
        if (this.onGround()) motion = new net.minecraft.world.phys.Vec3(motion.x * 0.7D, motion.y, motion.z * 0.7D);
        this.setDeltaMovement(motion);
    }
}
