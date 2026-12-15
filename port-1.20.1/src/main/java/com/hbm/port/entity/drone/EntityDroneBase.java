package com.hbm.port.entity.drone;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.item.EntityDroneBase}: the shared hover flight of the transport
 * and logistics drones.
 *
 * <p>Every value is the original one: the 0.75 x 0.75 hitbox, the {@code targetX/Y/Z} fields
 * defaulting to -1, the appearance byte (originally data watcher slot 10; 0 empty, 1 crate,
 * 2 barrel), the straight-line motion of {@code min(getSpeed(), distance)} toward the target,
 * the {@code +1} vertical push after a horizontal collision, and the four client smoke
 * particles at +/-1.125 blocks with a -0.2 vertical drift. The 1.7.10 client-side position
 * interpolation ({@code setPositionAndRotation2} / {@code turnProgress}) is replaced by the
 * 1.20.1 entity tracking lerp, like the ported conveyor items; the server-side motion that the
 * crate and waypoint checks read is unchanged.</p>
 */
public abstract class EntityDroneBase extends Entity {
    /** Original data watcher slot 10. */
    protected static final EntityDataAccessor<Byte> APPEARANCE =
            SynchedEntityData.defineId(EntityDroneBase.class, EntityDataSerializers.BYTE);

    public double targetX = -1;
    public double targetY = -1;
    public double targetZ = -1;

    protected EntityDroneBase(EntityType<? extends EntityDroneBase> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public void setTarget(double x, double y, double z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
    }

    /** Original appearance styles: 0 empty, 1 crate, 2 barrel. */
    public void setAppearance(int style) {
        this.entityData.set(APPEARANCE, (byte) style, true);
    }

    public int getAppearance() {
        return this.entityData.get(APPEARANCE);
    }

    public double getSpeed() {
        return 0.125D;
    }

    /** Original {@code entityDropItem(stack, 1F)}: an item entity at the drone position. */
    protected void dropItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || this.level().isClientSide) return;
        ItemEntity item = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), stack.copy());
        this.level().addFreshEntity(item);
    }

    /** Original {@code hitByEntity}: a player hit destroys the base drone without drops. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) return false;
        if (source.getEntity() instanceof Player) this.discard();
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    /** Original client smoke, spawned at the four rotor offsets every client tick. */
    private void spawnSmoke() {
        double y = this.getY() + 0.75D;
        this.level().addParticle(ParticleTypes.SMOKE, true, this.getX() + 1.125D, y, this.getZ(), 0, -0.2D, 0);
        this.level().addParticle(ParticleTypes.SMOKE, true, this.getX() - 1.125D, y, this.getZ(), 0, -0.2D, 0);
        this.level().addParticle(ParticleTypes.SMOKE, true, this.getX(), y, this.getZ() + 1.125D, 0, -0.2D, 0);
        this.level().addParticle(ParticleTypes.SMOKE, true, this.getX(), y, this.getZ() - 1.125D, 0, -0.2D, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.spawnSmoke();
            return;
        }
        Vec3 motion = Vec3.ZERO;
        if (this.targetY != -1) {
            Vec3 dist = new Vec3(this.targetX - this.getX(), this.targetY - this.getY(), this.targetZ - this.getZ());
            double length = dist.length();
            double speed = Math.min(this.getSpeed(), length);
            if (length > 0) motion = dist.normalize().multiply(speed, speed, speed);
        }
        if (this.horizontalCollision) motion = motion.add(0, 1, 0);
        this.setDeltaMovement(motion);
        this.loadNeighboringChunks();
        this.move(MoverType.SELF, motion);
    }

    /** Hook of the original {@code loadNeighboringChunks}; only the delivery drone overrides it. */
    protected void loadNeighboringChunks() { }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(APPEARANCE, (byte) 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("tX", this.targetX);
        tag.putDouble("tY", this.targetY);
        tag.putDouble("tZ", this.targetZ);
        tag.putByte("app", this.entityData.get(APPEARANCE));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("tY")) {
            this.targetX = tag.getDouble("tX");
            this.targetY = tag.getDouble("tY");
            this.targetZ = tag.getDouble("tZ");
        }
        this.entityData.set(APPEARANCE, tag.getByte("app"));
    }
}
