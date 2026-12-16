package com.hbm.port.item.deton;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityGrenadeBouncyGeneric} for the stick of dynamite, on the
 * {@code EntityGrenadeBouncyBase} physics: 0.25 hitbox, spawn at the thrower's eye with the
 * original 0.16 forward / 0.1 down offset, heading velocity 1.5 with inaccuracy 1, air drag 0.99,
 * water drag 0.8, gravity 0.03, wall bounces that reflect the motion and multiply it by the
 * generic grenade bounce factor 0.5, and a 60 tick timer ({@code ItemGenericGrenade.getMaxTimer}).
 *
 * <p>Deviations: the thrower is stored as a UUID (the port's grenade pattern) instead of the
 * original name string, and the entity only ever carries {@code stick_dynamite} — the fishing
 * variant and its dispenser behaviour are not ported. No renderer is registered.</p>
 */
public class DynamiteStickEntity extends Entity {
    public static final double GRAVITY = 0.03D;
    public static final double AIR_DRAG = 0.99D;
    public static final double WATER_DRAG = 0.8D;
    public static final double BOUNCE_MOD = 0.5D;

    /** {@code EntityGrenadeBouncyBase.timer}. */
    public int timer;
    /** True for {@code stick_dynamite_fishing}: same fuse/bounce, fishing explosion. */
    private boolean fishing;
    @Nullable private LivingEntity thrower;
    @Nullable private UUID throwerUUID;

    public DynamiteStickEntity(EntityType<? extends DynamiteStickEntity> type, Level level) {
        super(type, level);
    }

    public DynamiteStickEntity(Level level, LivingEntity living) {
        this(DetonRegistration.DYNAMITE_ENTITY.get(), level);
        this.thrower = living;
        this.throwerUUID = living.getUUID();
        float yaw = living.getYRot();
        double offsetX = -Math.cos(Math.toRadians(yaw)) * 0.16D;
        double offsetZ = -Math.sin(Math.toRadians(yaw)) * 0.16D;
        this.setPos(living.getX() + offsetX, living.getY() + living.getEyeHeight() - 0.1D,
                living.getZ() + offsetZ);
        this.setThrowableHeading(living.getViewVector(1.0F), 1.5F, 1.0F);
    }

    /** {@code EntityGrenadeBouncyBase.setThrowableHeading} with zero pitch adjustment. */
    public void setThrowableHeading(Vec3 direction, float velocity, float inaccuracy) {
        Vec3 motion = direction.normalize();
        motion = motion.add(this.random.nextGaussian() * 0.0075D * inaccuracy,
                this.random.nextGaussian() * 0.0075D * inaccuracy,
                this.random.nextGaussian() * 0.0075D * inaccuracy).scale(velocity);
        this.setDeltaMovement(motion);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180D / Math.PI));
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    public void setFishing(boolean fishing) { this.fishing = fishing; }
    public boolean isFishing() { return this.fishing; }

    @Nullable
    public LivingEntity getThrower() {
        if (this.thrower == null && this.throwerUUID != null && this.level() instanceof ServerLevel server) {
            Entity entity = server.getEntity(this.throwerUUID);
            if (entity instanceof LivingEntity living) this.thrower = living;
        }
        return this.thrower;
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();

        Vec3 pos = this.position();
        Vec3 motion = this.getDeltaMovement();
        BlockHitResult hit = this.level().clip(new ClipContext(pos, pos.add(motion),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean bounce = false;
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 hitPos = hit.getLocation();
            this.setPos(pos.x + (hitPos.x - pos.x) * 0.6D, pos.y + (hitPos.y - pos.y) * 0.6D,
                    pos.z + (hitPos.z - pos.z) * 0.6D);
            Vec3 reflected = motion;
            switch (hit.getDirection()) {
                case DOWN, UP -> reflected = new Vec3(motion.x, -motion.y, motion.z);
                case NORTH, SOUTH -> reflected = new Vec3(motion.x, motion.y, -motion.z);
                case WEST, EAST -> reflected = new Vec3(-motion.x, motion.y, motion.z);
            }
            bounce = true;
            if (reflected.length() > 0.05D) {
                HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "weapon.gBounce", 2.0F, 1.0F);
            }
            this.setDeltaMovement(reflected.scale(BOUNCE_MOD));
        }

        if (!bounce) {
            Vec3 current = this.getDeltaMovement();
            this.setPos(pos.x + current.x, pos.y + current.y, pos.z + current.z);
        }

        this.setYRot((float) (Math.atan2(this.getDeltaMovement().x, this.getDeltaMovement().z)
                * 180D / Math.PI));

        double drag = AIR_DRAG;
        if (this.isInWater()) {
            Vec3 current = this.getDeltaMovement();
            this.level().addParticle(net.minecraft.core.particles.ParticleTypes.BUBBLE,
                    this.getX() - current.x * 0.25D, this.getY() - current.y * 0.25D,
                    this.getZ() - current.z * 0.25D, current.x, current.y, current.z);
            drag = WATER_DRAG;
        }
        Vec3 current = this.getDeltaMovement();
        this.setDeltaMovement(current.x * drag, current.y * drag - GRAVITY, current.z * drag);

        this.timer++;
        if (this.timer >= StickDynamiteItem.FUSE_TICKS && !this.level().isClientSide) explode();
    }

    /** {@code EntityGrenadeBouncyGeneric.explode}. */
    public void explode() {
        if (this.isRemoved()) return;
        this.discard();
        if (this.fishing) {
            com.hbm.port.item.miscitems.FishingDynamite.explode(this.level(), this.getX(), this.getY(), this.getZ());
            return;
        }
        ((StickDynamiteItem) DetonRegistration.STICK_DYNAMITE.get()).explode(this, this.getThrower(), this.level(),
                this.getX(), this.getY(), this.getZ());
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("timer", this.timer);
        tag.putBoolean("fishing", this.fishing);
        if (this.throwerUUID != null) tag.putUUID("thrower", this.throwerUUID);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.timer = tag.getInt("timer");
        this.fishing = tag.getBoolean("fishing");
        if (tag.hasUUID("thrower")) this.throwerUUID = tag.getUUID("thrower");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
