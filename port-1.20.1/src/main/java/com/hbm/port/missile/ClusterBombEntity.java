package com.hbm.port.missile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the {@code EntityBulletBaseMK4} produced by {@code ExplosionChaos.cluster}: the
 * {@code cluster_submunition} config (life 1,200, gravity 0.025, no drag, speed 10) and the
 * {@code LAMBDA_SUBMUNITION} impact (7.5F, resolution 16, fixed 50 distance-scaled damage).
 *
 * <p>The original passed the missile's degree yaw/pitch into a constructor that treated them as
 * radians and multiplied by 180/PI again; that odd double conversion is kept so the volley has the
 * original spread rather than a "fixed" one.</p>
 */
public class ClusterBombEntity extends Projectile {
    public static final double SPEED = 10D;
    public static final double GRAVITY = 0.025D;
    public static final int LIFE = 1_200;

    private int age;

    public ClusterBombEntity(EntityType<? extends ClusterBombEntity> type, Level level) {
        super(type, level);
    }

    public ClusterBombEntity(Level level, double x, double y, double z, float yawRadians, float pitchRadians) {
        this(MissileRegistration.CLUSTER_BOMB_ENTITY.get(), level);
        this.setPos(x, y, z);
        this.setYRot(yawRadians * 180F / (float) Math.PI);
        this.setXRot(-pitchRadians * 180F / (float) Math.PI);
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
        double yaw = this.getYRot() / 180D * Math.PI;
        double pitch = this.getXRot() / 180D * Math.PI;
        this.setDeltaMovement(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.tickCount % 2 == 0) this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 0D, 0D, 0D);
            return;
        }
        if (++this.age > LIFE) { this.discard(); return; }

        Vec3 from = this.position();
        Vec3 to = from.add(this.getDeltaMovement().scale(SPEED));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation());
            MissileEffects.submunition(this.level(), this.getX(), this.getY(), this.getZ());
            this.discard();
            return;
        }
        this.setPos(to);
        this.setDeltaMovement(this.getDeltaMovement().add(0D, -GRAVITY, 0D));
        this.setYRot((float) (Math.atan2(this.getDeltaMovement().x, this.getDeltaMovement().z) * 180D / Math.PI));
        float horizontal = (float) Math.sqrt(this.getDeltaMovement().x * this.getDeltaMovement().x
                + this.getDeltaMovement().z * this.getDeltaMovement().z);
        this.setXRot((float) (Math.atan2(this.getDeltaMovement().y, horizontal) * 180D / Math.PI));
    }

    @Override public boolean isPickable() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("age", this.age);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.age = tag.getInt("age");
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }

    /** Builder used by the registration class; keeps the entity category in one place. */
    public static EntityType<ClusterBombEntity> type(String id) {
        return EntityType.Builder.<ClusterBombEntity>of(ClusterBombEntity::new, MobCategory.MISC)
                .sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(1).build(id);
    }
}
