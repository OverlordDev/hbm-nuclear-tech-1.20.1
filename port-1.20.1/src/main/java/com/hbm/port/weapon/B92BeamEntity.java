package com.hbm.port.weapon;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityB92Beam}, reduced to the flight, hit and damage
 * path. The original spawned a Fleija nuclear blast on every impact
 * ({@code EntityNukeExplosionMK3.statFacFleija(world, x, y, z, 10)} plus a rainbow cloud); those
 * entity types are not ported, so an impact applies the B92's declared {@code dmgMin..dmgMax}
 * damage instead and discards. The original blue plasma beam renderer is replaced by electric
 * spark particles along the path.
 *
 * <p>Flight values are the original ones: speed {@code 3.0F * 1.5F = 4.5} blocks per tick, no
 * gravity, size 0.5, a 100 tick lifetime and the same 0.16 side / -0.1 height muzzle offset.</p>
 */
public class B92BeamEntity extends Projectile {
    private static final EntityDataAccessor<Integer> DATA_BULLET_ID =
            SynchedEntityData.defineId(B92BeamEntity.class, EntityDataSerializers.INT);

    /** {@code new EntityB92Beam(world, shooter, 3.0F)} then {@code setThrowableHeading(..., 3.0F * 1.5F, 1.0F)}. */
    public static final float SPEED = 4.5F;
    public static final float INACCURACY = 1.0F;
    /** {@code if(this.ticksExisted > 100) this.setDead();} */
    public static final int MAX_LIFE = 100;

    private float damage;
    private int life = MAX_LIFE;

    public B92BeamEntity(EntityType<? extends B92BeamEntity> type, Level level) {
        super(type, level);
    }

    public B92BeamEntity(Level level, LivingEntity thrower, BulletConfig config, float damage) {
        this(level, thrower, config, damage, 0F);
    }

    public B92BeamEntity(Level level, LivingEntity thrower, BulletConfig config, float damage, float extraSpread) {
        this(GunRegistration.B92_BEAM.get(), level);
        this.setOwner(thrower);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;
        double yaw = thrower.getYRot() / 180.0D * Math.PI;
        this.setPos(thrower.getX() - Math.cos(yaw) * 0.16D,
                thrower.getY() + thrower.getEyeHeight() - 0.1D,
                thrower.getZ() - Math.sin(yaw) * 0.16D);
        double pitch = thrower.getXRot() / 180.0D * Math.PI;
        Vec3 direction = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        this.shoot(direction, config.velocity, config.spread + extraSpread);
    }

    /** {@code EntityThrowableNT.setThrowableHeading}: perturb, scale, then face the motion. */
    public void shoot(Vec3 direction, float velocity, float inaccuracy) {
        Vec3 motion = direction.normalize();
        motion = motion.add(random.nextGaussian() * 0.0075D * inaccuracy,
                random.nextGaussian() * 0.0075D * inaccuracy,
                random.nextGaussian() * 0.0075D * inaccuracy).scale(velocity);
        this.setDeltaMovement(motion);
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180.0D / Math.PI));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180.0D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    /** The original added {@code rand.nextGaussian() * min(i * 0.2, 1)} per axis for i > 0. */
    public void push(double x, double y, double z) {
        this.setDeltaMovement(this.getDeltaMovement().add(x, y, z));
    }

    public void setBulletConfig(BulletConfig config) { this.entityData.set(DATA_BULLET_ID, config.id); }

    public BulletConfig getBulletConfig() {
        int id = this.entityData.get(DATA_BULLET_ID);
        return id >= 0 && id < BulletConfig.CONFIGS.size() ? BulletConfig.CONFIGS.get(id) : null;
    }

    public float getDamage() { return damage; }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BULLET_ID, 0);
    }

    @Override
    public void tick() {
        super.tick();
        BulletConfig config = getBulletConfig();
        if (config == null || this.tickCount > life) {
            this.discard();
            return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        Entity hitEntity = this.findHitEntity(from, to, config);
        if (hitEntity != null) {
            this.hitEntity(hitEntity, config);            return;
        }

        if (!config.isSpectral) {
            BlockHitResult blockHit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (blockHit.getType() != HitResult.Type.MISS) {
                this.hitBlock(blockHit);
                return;
            }
        }

        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        if (this.level().isClientSide) this.spawnTrail(from, to);
    }

    private Entity findHitEntity(Vec3 from, Vec3 to, BulletConfig config) {
        if (!config.impactsEntities) return null;
        Entity nearest = null;
        double nearestDistance = 0D;
        AABB box = this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0D);
        List<Entity> candidates = this.level().getEntities(this, box,
                entity -> entity.isAlive() && entity.isPickable()
                        && (entity != this.getOwner() || this.tickCount >= config.selfDamageDelay));
        for (Entity candidate : candidates) {
            Optional<Vec3> intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, to);
            if (intercept.isEmpty()) continue;
            double distance = from.distanceToSqr(intercept.get());
            if (distance < nearestDistance || nearestDistance == 0D) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private void hitEntity(Entity hit, BulletConfig config) {
        if (!this.level().isClientSide) {
            DamageSource source = this.level().damageSources().thrown(this, this.getOwner());
            float dealt = this.damage;
            if (hit instanceof LivingEntity living && config.headshotMult > 1.0F) {
                double head = living.getBbHeight() - living.getEyeHeight();
                Vec3 hitVec = hit.position().add(0, living.getBbHeight() * 0.5D, 0);
                if (hitVec.y > living.getY() + living.getBbHeight() - head * 2.0D) dealt *= config.headshotMult;
            }
            hit.hurt(source, dealt);
            if (config.knockbackMult > 0F && hit instanceof LivingEntity living) {
                Vec3 direction = this.getDeltaMovement().normalize();
                living.knockback(config.knockbackMult, -direction.x, -direction.z);
            }
        }
        this.discard();
    }

    private void hitBlock(BlockHitResult hit) {
        if (this.level().isClientSide) {
            for (int i = 0; i < 8; i++) {
                Vec3 point = hit.getLocation();
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 0, 0, 0);
            }
        }
        this.discard();
    }

    private void spawnTrail(Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(1, (int) Math.ceil(delta.length() * 2.0D));
        for (int i = 0; i < steps; i++) {
            Vec3 point = from.add(delta.scale(i / (double) steps));
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 0, 0, 0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("bullet", this.entityData.get(DATA_BULLET_ID));
        tag.putFloat("damage", this.damage);
        tag.putInt("life", this.life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BULLET_ID, tag.getInt("bullet"));
        this.damage = tag.getFloat("damage");
        int savedLife = tag.getInt("life");
        this.life = savedLife <= 0 ? MAX_LIFE : savedLife;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
