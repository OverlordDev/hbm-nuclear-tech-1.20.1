package com.hbm.port.entity.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Port of {@code EntityChlorineFX}: 700-800 tick drifting poison cloud calling {@code ExplosionChaos.poison}. */
public class ChlorineFxEntity extends ModFxEntity {
    public ChlorineFxEntity(EntityType<? extends ChlorineFxEntity> type, Level level) {
        super(type, level);
        this.setPos(0D, 0D, 0D);
    }

    public ChlorineFxEntity(EntityType<? extends ChlorineFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz) {
        this(type, level, x, y, z, mx, my, mz, 1F);
    }

    public ChlorineFxEntity(EntityType<? extends ChlorineFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz, float scale) {
        super(type, level, x, y, z, 0D, 0D, 0D);
        this.initCloudMotion(mx, my, mz, scale);
    }

    @Override
    public void tick() {
        super.basePositions();
        if (this.maxAge < 700) this.maxAge = this.random.nextInt(101) + 700;
        if (this.random.nextInt(50) == 0) {
            FxEffects.poisonCloud(this.level(), this.getX(), this.getY(), this.getZ(), 2D);
        }
        this.particleAge++;
        if (this.particleAge >= this.maxAge) {
            this.discard();
            return;
        }
        var motion = this.getDeltaMovement();
        motion = motion.scale(0.7599999785423279D);
        if (this.onGround()) motion = new net.minecraft.world.phys.Vec3(motion.x * 0.7D, motion.y, motion.z * 0.7D);
        if (this.level().isRainingAt(BlockPos.containing(this.getX(), this.getY(), this.getZ()))) {
            motion = motion.subtract(0D, 0.01D, 0D);
        }
        this.setDeltaMovement(motion);
        double subdivisions = 4D;
        for (int i = 0; i < 4; i++) {
            double nx = this.getX() + motion.x / subdivisions;
            double ny = this.getY() + motion.y / subdivisions;
            double nz = this.getZ() + motion.z / subdivisions;
            this.setPos(nx, ny, nz);
            BlockPos pos = BlockPos.containing(nx, ny, nz);
            if (this.level().getBlockState(pos).isSolidRender(this.level(), pos)) {
                if (this.random.nextInt(5) != 0) this.discard();
                this.setPos(nx - motion.x / subdivisions, ny - motion.y / subdivisions, nz - motion.z / subdivisions);
                this.setDeltaMovement(0D, 0D, 0D);
            }
        }
    }
}
