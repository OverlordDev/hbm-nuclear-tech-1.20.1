package com.hbm.port.entity.fx;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityTom}: falls straight down at 0.5 blocks/tick, plays {@code alarm.chime} at
 * volume 10,000 every 100 ticks and on hitting a block (or y &lt; 10) spawns a 600 block
 * {@link TomBlastEntity} and a 500 tick {@link CloudTomEntity}.
 */
public class TomEntity extends Entity {
    public static final double FALL_SPEED = -0.5D;
    public static final int CHIME_INTERVAL = 100;
    public static final int BLAST_RANGE = 600;
    public static final int CLOUD_AGE = 500;

    public TomEntity(EntityType<? extends TomEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public TomEntity(Level level) {
        this(FxEntityRegistration.TOM.get(), level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        this.setPos(this.getX() + this.getDeltaMovement().x, this.getY() + this.getDeltaMovement().y,
                this.getZ() + this.getDeltaMovement().z);

        if (this.tickCount % CHIME_INTERVAL == 0) {
            HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "alarm.chime", 10000F, 1F);
        }

        this.setDeltaMovement(0D, FALL_SPEED, 0D);

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (!this.level().getBlockState(pos).isAir() || this.getY() < 10D) {
            if (!this.level().isClientSide) {
                TomBlastEntity blast = new TomBlastEntity(FxEntityRegistration.TOM_BLAST.get(), this.level());
                blast.setPos(this.getX(), this.getY(), this.getZ());
                blast.destructionRange = BLAST_RANGE;
                this.level().addFreshEntity(blast);

                CloudTomEntity cloud = new CloudTomEntity(FxEntityRegistration.CLOUD_TOM.get(), this.level(), CLOUD_AGE);
                cloud.setPos(this.getX(), this.getY(), this.getZ());
                this.level().addFreshEntity(cloud);
            }
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 500000D; }
    @Override public boolean isPickable() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
