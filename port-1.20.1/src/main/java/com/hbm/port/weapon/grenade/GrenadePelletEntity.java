package com.hbm.port.weapon.grenade;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
 * The fragmentation and cluster submunition of the grenade fillings. The 1.7.10 code reused
 * {@code EntityBulletBaseMK4}; this is the tiny subset those three configs need: straight flight
 * with optional gravity, lifetime, optional small explosion on impact and the fragmentation
 * ricochet. No renderer, no casing, no damage-class handler.
 *
 * <p>Cluster: damage 15 (heavy 30), life 100, gravity 0.04, explosion 1.5 (heavy 5.0).
 * Fragmentation: damage 10, life 3, gravity 0, ricochet angle 90 and two ricochets, exactly the
 * {@code ItemGrenadeFilling.fragmentation} config.</p>
 */
public class GrenadePelletEntity extends Entity {
    @Nullable private LivingEntity owner;
    @Nullable private UUID ownerUUID;
    private float damage;
    private int life;
    private double gravity;
    private float explosionRadius;
    private double velocity;
    private int ricochets;

    public GrenadePelletEntity(EntityType<? extends GrenadePelletEntity> type, Level level) {
        super(type, level);
    }

    public GrenadePelletEntity(Level level, @Nullable LivingEntity owner, float damage, int life,
            double gravity, float explosionRadius, double velocity, double motionX, double motionY,
            double motionZ) {
        this(GrenadeRegistration.GRENADE_PELLET.get(), level);
        this.owner = owner;
        this.ownerUUID = owner == null ? null : owner.getUUID();
        this.damage = damage;
        this.life = life;
        this.gravity = gravity;
        this.explosionRadius = explosionRadius;
        this.velocity = velocity;
        Vec3 motion = new Vec3(motionX, motionY, motionZ);
        this.setDeltaMovement(motion);
        double horizontal = Math.sqrt(motionX * motionX + motionZ * motionZ);
        this.setYRot((float) (Math.atan2(motionX, motionZ) * 180D / Math.PI));
        this.setXRot((float) (Math.atan2(motionY, horizontal) * 180D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Nullable
    public LivingEntity getThrower() {
        if (this.owner == null && this.ownerUUID != null && this.level() instanceof ServerLevel server) {
            Entity entity = server.getEntity(this.ownerUUID);
            if (entity instanceof LivingEntity living) this.owner = living;
        }
        return this.owner;
    }

    public float getDamage() { return damage; }
    public float getExplosionRadius() { return explosionRadius; }
    public int getLife() { return life; }
    public double getVelocity() { return velocity; }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount > this.life) {
            this.discard();
            return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 delta = motion.scale(this.velocity);
        Vec3 to = from.add(delta);
        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 entityTo = blockHit == null ? to : blockHit.getLocation();

        Entity nearest = null;
        Vec3 nearestHit = null;
        double nearestDistance = 0D;
        List<Entity> entities = this.level().getEntities(this,
                this.getBoundingBox().expandTowards(delta).inflate(0.3D));
        for (Entity entity : entities) {
            if (!entity.isAlive() || !entity.isPickable()) continue;
            if (entity == this.getThrower() && this.tickCount < 2) continue;
            Optional<Vec3> intercept = entity.getBoundingBox().inflate(0.3D).clip(from, entityTo);
            if (intercept.isEmpty()) continue;
            double distance = from.distanceToSqr(intercept.get());
            if (nearest == null || distance < nearestDistance) {
                nearest = entity;
                nearestHit = intercept.get();
                nearestDistance = distance;
            }
        }

        if (nearest != null) {
            this.hitEntity(nearest);
            return;
        }
        if (blockHit != null) {
            this.hitBlock(blockHit.getLocation(), blockHit.getDirection());
            return;
        }

        this.setPos(to);
        if (this.gravity != 0D) this.setDeltaMovement(motion.x, motion.y - this.gravity, motion.z);    }

    private void hitEntity(Entity target) {
        if (this.explosionRadius > 0F) {
            if (this.explosionRadius <= 2F) {
                GrenadeExplosion.tinyExplode(this.level(), this.getThrower(), this.getX(), this.getY(),
                        this.getZ(), this.explosionRadius, this.damage);
            } else {
                GrenadeExplosion.explode(this.level(), this.getThrower(), this.getX(), this.getY(),
                        this.getZ(), this.explosionRadius, this.damage);
            }
        } else {
            target.hurt(this.level().damageSources().thrown(this, this.getThrower()), this.damage);
        }
        this.discard();
    }

    private void hitBlock(Vec3 location, Direction face) {
        if (this.explosionRadius > 0F) {
            Vec3 at = this.explosionRadius <= 2F
                    ? location.add(face.getStepX() * 0.25D, face.getStepY() * 0.25D, face.getStepZ() * 0.25D)
                    : location;
            if (this.explosionRadius <= 2F) {
                GrenadeExplosion.tinyExplode(this.level(), this.getThrower(), at.x, at.y, at.z,
                        this.explosionRadius, this.damage);
            } else {
                GrenadeExplosion.explode(this.level(), this.getThrower(), at.x, at.y, at.z,
                        this.explosionRadius, this.damage);
            }
            this.discard();
            return;
        }
        if (this.ricochets >= 2) {
            this.discard();
            return;
        }
        this.ricochets++;
        switch (face.getAxis()) {
            case X -> this.setDeltaMovement(-this.getDeltaMovement().x, this.getDeltaMovement().y, this.getDeltaMovement().z);
            case Y -> this.setDeltaMovement(this.getDeltaMovement().x, -this.getDeltaMovement().y, this.getDeltaMovement().z);
            case Z -> this.setDeltaMovement(this.getDeltaMovement().x, this.getDeltaMovement().y, -this.getDeltaMovement().z);
        }
        this.setPos(location);
        this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("damage", this.damage);
        tag.putInt("life", this.life);
        tag.putDouble("gravity", this.gravity);
        tag.putFloat("explosionRadius", this.explosionRadius);
        tag.putDouble("velocity", this.velocity);
        tag.putInt("ricochets", this.ricochets);
        if (this.ownerUUID != null) tag.putUUID("owner", this.ownerUUID);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.damage = tag.getFloat("damage");
        this.life = tag.getInt("life");
        this.gravity = tag.getDouble("gravity");
        this.explosionRadius = tag.getFloat("explosionRadius");
        this.velocity = tag.getDouble("velocity");
        this.ricochets = tag.getInt("ricochets");
        if (tag.hasUUID("owner")) this.ownerUUID = tag.getUUID("owner");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
