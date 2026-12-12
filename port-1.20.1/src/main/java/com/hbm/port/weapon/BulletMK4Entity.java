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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * Port of {@code com.hbm.entity.projectile.EntityBulletBaseMK4}, the projectile the Sedna bullet
 * configs were written for. Flight values come from {@link BulletConfig}: velocity blocks per tick,
 * gravity per tick, lifetime in ticks, spread as per-axis inaccuracy, headshot, knockback,
 * ricochet and penetration.
 *
 * <p>The original had no renderer in this slice, so the tracer is replaced by a small smoke/spark
 * trail. Black-powder configs additionally emit the original muzzle smoke cloud on the first tick.
 * The custom damage-class/armor resistance handler, the submunition and hitscan gun hooks, and the
 * chunk-loading projectile type are not ported; armor threshold negation and armor piercing are
 * stored on the config but have no effect because 1.7.10's DR handler is absent.</p>
 */
public class BulletMK4Entity extends Projectile {
    private static final EntityDataAccessor<Integer> DATA_BULLET_ID =
            SynchedEntityData.defineId(BulletMK4Entity.class, EntityDataSerializers.INT);

    private float damage;
    private int life = 30;
    private int ricochets;

    public BulletMK4Entity(EntityType<? extends BulletMK4Entity> type, Level level) {
        super(type, level);
    }

    public BulletMK4Entity(Level level, LivingEntity thrower, BulletConfig config, float damage, float spread,
            double sideOffset, double heightOffset, double frontOffset) {
        this(Guns2Registration.BULLET_MK4.get(), level);
        this.setOwner(thrower);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;

        double yaw = thrower.getYRot() / 180.0D * Math.PI;
        double pitch = thrower.getXRot() / 180.0D * Math.PI;
        Vec3 offset = new Vec3(sideOffset, heightOffset, frontOffset).xRot((float) -pitch).yRot((float) -yaw);
        this.setPos(thrower.getX() + offset.x, thrower.getY() + thrower.getEyeHeight() + offset.y,
                thrower.getZ() + offset.z);

        Vec3 direction = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        this.shoot(direction, config.velocity, spread);
    }

    /** {@code EntityThrowableNT.setThrowableHeading} with the MK4's {@code headingForceMult = 1.0}. */
    public void shoot(Vec3 direction, float velocity, float inaccuracy) {
        Vec3 motion = direction.normalize();
        motion = motion.add(random.nextGaussian() * inaccuracy,
                random.nextGaussian() * inaccuracy,
                random.nextGaussian() * inaccuracy).scale(velocity);
        this.setDeltaMovement(motion);
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180.0D / Math.PI));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180.0D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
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
        if (this.level().isClientSide) {
            if (config.blackPowder && this.tickCount == 1) this.spawnPowderSmoke();
            this.spawnTrail();
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        /* The original clips blocks first and only looks for entities up to that hit. */
        BlockHitResult blockHit = config.isSpectral ? null
                : this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit != null && blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 entityTo = blockHit == null ? to : blockHit.getLocation();

        if (config.impactsEntities && this.hitEntities(from, entityTo, config)) return;
        if (blockHit != null) {
            this.hitBlock(blockHit, config);
            return;
        }

        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        if (config.gravity != 0D) this.setDeltaMovement(motion.x, motion.y - config.gravity, motion.z);
    }

    /** Particles-per-tick of the original, for every projectile of a shotgun config. */
    private void spawnPowderSmoke() {
        Vec3 motion = this.getDeltaMovement().normalize();
        for (int i = 0; i < 10; i++) {
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(),
                    -motion.x * 0.25D + this.random.nextGaussian() * 0.1D,
                    -motion.y * 0.25D + this.random.nextGaussian() * 0.1D,
                    -motion.z * 0.25D + this.random.nextGaussian() * 0.1D);
        }
    }

    private void spawnTrail() {
        if (this.tickCount % 2 != 0) return;
        Vec3 motion = this.getDeltaMovement().normalize();
        this.level().addParticle(ParticleTypes.CRIT, this.getX() - motion.x * 0.5D, this.getY() - motion.y * 0.5D,
                this.getZ() - motion.z * 0.5D, 0, 0, 0);
    }

    /** Returns true when the projectile was stopped by an entity hit. */
    private boolean hitEntities(Vec3 from, Vec3 to, BulletConfig config) {
        AABB box = this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0D);
        List<Entity> candidates = this.level().getEntities(this, box,
                entity -> entity.isAlive() && entity.isPickable()
                        && (entity != this.getOwner() || this.tickCount >= config.selfDamageDelay));
        Entity nearest = null;
        Vec3 nearestHit = null;
        double nearestDistance = 0D;
        for (Entity candidate : candidates) {
            Optional<Vec3> intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, to);
            if (intercept.isEmpty()) continue;
            if (config.doesPenetrate) {
                if (this.hitEntity(candidate, intercept.get(), config)) {
                    this.discard();
                    return true;
                }
                continue;
            }
            double distance = from.distanceToSqr(intercept.get());
            if (distance < nearestDistance || nearestDistance == 0D) {
                nearest = candidate;
                nearestHit = intercept.get();
                nearestDistance = distance;
            }
        }
        if (nearest == null) return false;
        boolean stopped = this.hitEntity(nearest, nearestHit, config);
        if (stopped) this.discard();
        return stopped;
    }

    /** Returns true when the projectile was stopped by this hit. */
    private boolean hitEntity(Entity hit, Vec3 hitVec, BulletConfig config) {
        if (config.impactEffect == BulletConfig.ImpactEffect.EXPLODE
                || config.impactEffect == BulletConfig.ImpactEffect.TINY_EXPLODE) {
            this.setPos(hitVec);
            this.explode(config.impactEffect == BulletConfig.ImpactEffect.TINY_EXPLODE ? 1.5F : 2F);
            return true;
        }
        float dealt = this.damage;
        if (hit instanceof LivingEntity living && config.headshotMult > 1.0F) {
            double head = living.getBbHeight() - living.getEyeHeight();
            if (hitVec.y > living.getY() + living.getBbHeight() - head * 2.0D) dealt *= config.headshotMult;
        }
        if (!this.level().isClientSide) {
            DamageSource source = this.level().damageSources().thrown(this, this.getOwner());
            float before = hit instanceof LivingEntity living ? living.getHealth() : 0F;
            hit.hurt(source, dealt);
            float lost = hit instanceof LivingEntity living ? Math.max(before - living.getHealth(), 0F) : dealt;
            if (config.knockbackMult > 0F && hit instanceof LivingEntity living) {
                Vec3 direction = this.getDeltaMovement().normalize();
                living.knockback(config.knockbackMult, -direction.x, -direction.z);
            }
            if (config.damageFalloffByPen) this.damage -= lost * 0.5F;
        }
        if (!this.level().isClientSide && hit instanceof LivingEntity living) {
            if (config.impactEffect == BulletConfig.ImpactEffect.PHOSPHORUS) living.setSecondsOnFire(15);
            if (config.impactEffect == BulletConfig.ImpactEffect.ANTHRAX) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 15 * 20, 1));
            }
        }
        return !config.doesPenetrate || this.damage < 0F;
    }

    /** Stops, ricochets or explodes the projectile on this block hit. */
    private void hitBlock(BlockHitResult hit, BulletConfig config) {
        if (config.impactEffect == BulletConfig.ImpactEffect.EXPLODE
                || config.impactEffect == BulletConfig.ImpactEffect.TINY_EXPLODE) {
            this.setPos(hit.getLocation());
            this.explode(config.impactEffect == BulletConfig.ImpactEffect.TINY_EXPLODE ? 1.5F : 2F);
            return;
        }
        if (this.tryRicochet(hit, config)) return;
        this.discard();
    }

    private boolean tryRicochet(BlockHitResult hit, BulletConfig config) {
        if (config.ricochetAngle <= 0F) return false;
        Vec3 normal = new Vec3(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ());
        Vec3 motion = this.getDeltaMovement().normalize();
        double dot = Math.max(-1D, Math.min(1D, motion.dot(normal)));
        double angle = Math.abs(Math.toDegrees(Math.acos(dot)) - 90D);
        if (angle > config.ricochetAngle) return false;

        this.ricochets++;
        if (this.ricochets > config.maxRicochetCount) {
            this.discard();
            return true;
        }
        switch (hit.getDirection().getAxis()) {
            case X -> this.setDeltaMovement(-this.getDeltaMovement().x, this.getDeltaMovement().y, this.getDeltaMovement().z);
            case Y -> this.setDeltaMovement(this.getDeltaMovement().x, -this.getDeltaMovement().y, this.getDeltaMovement().z);
            case Z -> this.setDeltaMovement(this.getDeltaMovement().x, this.getDeltaMovement().y, -this.getDeltaMovement().z);
        }
        this.setPos(hit.getLocation());
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARROW_HIT,
                SoundSource.PLAYERS, 0.25F, 1.0F);
        return true;
    }

    /** {@code Lego.standardExplode(bullet, mop, 2F)}; the 7.62mm high-explosive round uses 1.5. */
    private void explode(float radius) {
        if (!this.level().isClientSide) {
            this.level().explode(this.getOwner(), this.getX(), this.getY(), this.getZ(), radius,
                    Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("bullet", this.entityData.get(DATA_BULLET_ID));
        tag.putFloat("damage", this.damage);
        tag.putInt("life", this.life);
        tag.putInt("ricochets", this.ricochets);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BULLET_ID, tag.getInt("bullet"));
        this.damage = tag.getFloat("damage");
        int savedLife = tag.getInt("life");
        this.life = savedLife <= 0 ? 30 : savedLife;
        this.ricochets = tag.getInt("ricochets");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
