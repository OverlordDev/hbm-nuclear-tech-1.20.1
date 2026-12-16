package com.hbm.port.entity.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityBurningFOEQ}: falling satellite with gravity to -4, and on hitting a
 * block 25 vanilla 10F explosions at gaussian +-5 offsets plus the 35 block waste conversion.
 */
public class BurningFoeqEntity extends Entity {
    public BurningFoeqEntity(EntityType<? extends BurningFoeqEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public BurningFoeqEntity(Level level) {
        this(FxEntityRegistration.BURNING_FOEQ.get(), level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        var motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        if (motion.y > -4D) this.setDeltaMovement(motion.x, motion.y - 0.1D, motion.z);
        this.rotation();

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (!this.level().getBlockState(pos).isAir()) {
            if (!this.level().isClientSide) {
                for (int i = 0; i < 25; i++) {
                    this.level().explode(null,
                            this.getX() + 0.5D + this.random.nextGaussian() * 5D,
                            this.getY() + 0.5D + this.random.nextGaussian() * 5D,
                            this.getZ() + 0.5D + this.random.nextGaussian() * 5D,
                            10F, this.random.nextBoolean(), Level.ExplosionInteraction.TNT);
                }
                FxEffects.waste(this.level(), (int) Math.floor(this.getX()), (int) Math.floor(this.getY()),
                        (int) Math.floor(this.getZ()), 35);
            }
            this.discard();
        }
    }

    public void rotation() {
        var motion = this.getDeltaMovement();
        float horizontal = (float) Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180D / Math.PI));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI) - 90F);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 100000D * 100000D; }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
