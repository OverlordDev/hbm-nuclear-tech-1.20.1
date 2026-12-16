package com.hbm.port.entity.mob2;

import com.hbm.port.explosion.ExplosionVNT;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityTorpedo}: gravity 0.04 (terminal -2.5); on a
 * non-air own cell the server removes it and runs a 20 strength standard {@link ExplosionVNT}.
 * Client bf particles omitted.
 */
public class EntityTorpedo extends Entity {
    public EntityTorpedo(EntityType<? extends EntityTorpedo> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        double my = motion.y - 0.04D;
        if (my < -2.5D) my = -2.5D;
        this.setDeltaMovement(motion.x, my, motion.z);
        BlockPos cell = new BlockPos((int) this.getX(), (int) this.getY(), (int) this.getZ());
        if (!this.level().getBlockState(cell).isAir() && !this.level().isClientSide()) {
            this.discard();
            new ExplosionVNT(this.level(), this.getX(), this.getY(), this.getZ(), 20.0F)
                    .makeStandard().explode();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 25000.0D;
    }
}
