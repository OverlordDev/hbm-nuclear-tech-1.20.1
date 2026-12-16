package com.hbm.port.entity.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Port of {@code EntityOrangeFX}: 900-1200 tick agent orange cloud calling poison every 50
 * ticks; on hitting a non-air block it dies and applies the 3x3x3 solinium conversion (grass
 * becomes coarse dirt, everything else runs {@code ExplosionNukeGeneric.solinium}). Like the
 * original {@code writeToNBTOptional() == false} + dead-on-read, a reloaded entity discards.
 */
public class OrangeFxEntity extends ModFxEntity {
    public OrangeFxEntity(EntityType<? extends OrangeFxEntity> type, Level level) {
        super(type, level);
        this.setPos(0D, 0D, 0D);
    }

    public OrangeFxEntity(EntityType<? extends OrangeFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz) {
        this(type, level, x, y, z, mx, my, mz, 1F);
    }

    public OrangeFxEntity(EntityType<? extends OrangeFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz, float scale) {
        super(type, level, x, y, z, 0D, 0D, 0D);
        var base = this.getDeltaMovement();
        this.setDeltaMovement(base.x * 0.1D + mx, base.y * 0.1D + my, base.z * 0.1D + mz);
        float shade = (float) (Math.random() * 0.3D);
        this.particleRed = this.particleGreen = this.particleBlue = shade;
        this.particleScale *= 0.75F;
        this.particleScale *= scale;
        this.smokeParticleScale = this.particleScale;
    }

    @Override
    public void tick() {
        this.basePositions();
        if (this.maxAge < 900) this.maxAge = this.random.nextInt(301) + 900;
        if (!this.level().isClientSide && this.random.nextInt(50) == 0) {
            FxEffects.poisonCloud(this.level(), (int) this.getX(), (int) this.getY(), (int) this.getZ(), 2D);
        }
        this.particleAge++;
        if (this.particleAge >= this.maxAge) {
            this.discard();
            return;
        }
        var motion = this.getDeltaMovement().scale(0.86D);
        motion = motion.subtract(0D, 0.1D, 0D);
        this.setDeltaMovement(motion);
        double subdivisions = 4D;
        for (int i = 0; i < 4; i++) {
            double nx = this.getX() + motion.x / subdivisions;
            double ny = this.getY() + motion.y / subdivisions;
            double nz = this.getZ() + motion.z / subdivisions;
            this.setPos(nx, ny, nz);
            BlockPos pos = BlockPos.containing(nx, ny, nz);
            if (!this.level().getBlockState(pos).isAir()) {
                this.discard();
                for (int a = -1; a < 2; a++) for (int b = -1; b < 2; b++) for (int c = -1; c < 2; c++) {
                    BlockPos side = new BlockPos((int) Math.floor(nx) + a, (int) Math.floor(ny) + b,
                            (int) Math.floor(nz) + c);
                    if (this.level().getBlockState(side).is(Blocks.GRASS_BLOCK)) {
                        this.level().setBlock(side, Blocks.COARSE_DIRT.defaultBlockState(), 3);
                    } else {
                        FxEffects.solinium(this.level(), side);
                    }
                }
                return;
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("agentOrange", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.discard();
    }
}
