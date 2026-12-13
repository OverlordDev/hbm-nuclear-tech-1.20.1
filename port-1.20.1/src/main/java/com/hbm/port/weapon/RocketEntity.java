package com.hbm.port.weapon;

import java.util.List;
import java.util.Optional;
import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig.Guidance;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.grenade.GrenadeExplosion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Port of the rocket behaviour of {@code com.hbm.entity.projectile.EntityBulletBaseMK4} combined
 * with the {@code XFactoryRocket} rocket configs. In 1.7.10 the launchers fired ordinary MK4
 * bullets whose {@code onUpdate} lambda raised {@code accel}; this port gives those rounds their own
 * entity type so the flight, guidance and impact rules are readable in one place.
 *
 * <p>Flight values are the original ones: the spawned motion is a unit heading, the effective speed
 * is {@code config.velocity + accel} (0 + accel for the five standard rockets, a constant 7 for the
 * fliegerfaust), gravity is 0, air drag is 1 and the acceleration grows by 0.4 per tick up to 7
 * (4 for the quadro steering rocket). Lifetime is the config's 300 or 400 ticks.</p>
 *
 * <p>Guidance: the shared MK4 lock-on turn ({@code turn = 0.005 * ticksExisted}) is applied while a
 * target is set; {@link Guidance#AIM} adds the quadro's
 * {@code LAMBDA_STEERING_ACCELERATE} crosshair steering. The port's aim keybind is not ported, so
 * that steering is always active for the quadro rocket; the original only steered while aiming.</p>
 *
 * <p>Impacts: the five {@code XFactoryRocket} lambdas are ported with their original radii and
 * damage multipliers. The explosion entity damage reuses the ported {@code EntityProcessorCrossSmooth}
 * helper, block destruction uses {@code BlockAllocatorStandard}, and the incendiary/phosphorus
 * lingering fire uses {@link LingeringFireEntity}. The red-brick "corrupted" shaft of the laser
 * config is not ported because the port has no red brick block.</p>
 */
public class RocketEntity extends Projectile {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** Original {@code EntityBulletBaseMK4} size, fire immunity and render distance weight. */
    public static final RegistryObject<EntityType<RocketEntity>> ROCKET = ENTITY_TYPES.register("entity_rocket_mk4",
            () -> EntityType.Builder.<RocketEntity>of(RocketEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("entity_rocket_mk4"));

    /** Original {@code LAMBDA_STANDARD_ACCELERATE}: {@code accel += 0.4D} per tick. */
    public static final double ACCEL_STEP = 0.4D;
    /** Original {@code LAMBDA_STANDARD_ACCELERATE} cap. */
    public static final float ACCEL_CAP = 7F;
    /** Original {@code LAMBDA_STEERING_ACCELERATE} cap. */
    public static final float STEERING_CAP = 4F;
    /** Original MK4 lock-on turn rate per tick. */
    public static final float LOCKON_TURN = 0.005F;

    private static final EntityDataAccessor<Integer> DATA_BULLET_ID =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);

    private float damage;
    private int life = 300;
    private int age;
    private double accel;
    private Entity lockonTarget;
    private int lockonTargetId = -1;

    public RocketEntity(EntityType<? extends RocketEntity> type, Level level) {
        super(type, level);
    }

    /**
     * {@code EntityBulletBaseMK4(EntityLivingBase, BulletConfig, float, float, double, double, double)}
     * with the rocket config: unit heading, muzzle offset and an optional lock-on target.
     */
    public RocketEntity(Level level, LivingEntity thrower, BulletConfig config, float damage, float spread,
            double sideOffset, double heightOffset, double frontOffset, Entity lockonTarget) {
        this(ROCKET.get(), level);
        this.setOwner(thrower);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;
        this.lockonTarget = lockonTarget;
        if (lockonTarget != null) this.lockonTargetId = lockonTarget.getId();

        double yaw = thrower.getYRot() / 180.0D * Math.PI;
        double pitch = thrower.getXRot() / 180.0D * Math.PI;
        Vec3 offset = new Vec3(sideOffset, heightOffset, frontOffset).xRot((float) -pitch).yRot((float) -yaw);
        this.setPos(thrower.getX() + offset.x, thrower.getY() + thrower.getEyeHeight() + offset.y,
                thrower.getZ() + offset.z);

        Vec3 direction = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        this.shoot(direction, 1.0F, spread);
    }

    /**
     * Turret launch: the original Richard turret spawned an {@code EntityBulletBaseMK4} with the
     * rocket config and set {@code lockonTarget} on it. Angles are radians with the negated pitch
     * of the original turret constructor and there is no thrower.
     */
    public RocketEntity(Level level, BulletConfig config, float damage, float spread, float yaw,
            float pitch, Entity lockonTarget) {
        this(ROCKET.get(), level);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;
        this.lockonTarget = lockonTarget;
        if (lockonTarget != null) this.lockonTargetId = lockonTarget.getId();
        Vec3 direction = new Vec3(-Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch),
                Math.cos(yaw) * Math.cos(pitch));
        this.shoot(direction, 1.0F, spread);
    }

    /** {@code EntityThrowableNT.setThrowableHeading}, with the original 1.0 heading force. */
    public void shoot(Vec3 direction, float velocity, float inaccuracy) {
        Vec3 motion = direction.normalize();
        motion = motion.add(random.nextGaussian() * inaccuracy, random.nextGaussian() * inaccuracy,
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
    public int getLife() { return life; }
    public int getAge() { return age; }
    public double getAccel() { return accel; }
    public int getLockonTargetId() { return lockonTargetId; }
    public void setLockonTargetId(int id) { this.lockonTargetId = id; this.lockonTarget = null; }

    /** Original impact radius of the loaded {@code XFactoryRocket} lambda. */
    public float getExplosionRadius() {
        BulletConfig config = getBulletConfig();
        if (config == null) return 0F;
        return switch (config.impactEffect) {
            case ROCKET_HE, ROCKET_DEMO -> 5F;
            case ROCKET_HEAT -> 3.5F;
            case ROCKET_INC, ROCKET_PHOSPHORUS -> 3F;
            case ROCKET_MICRO -> 1.5F;
            default -> 0F;
        };
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BULLET_ID, 0);
    }

    @Override
    public void tick() {
        super.tick();
        BulletConfig config = getBulletConfig();
        if (config == null) {
            this.discard();
            return;
        }
        if (this.level().isClientSide) {
            this.spawnTrail();
            return;
        }
        this.age++;
        if (this.age > this.life) {
            this.discard();
            return;
        }

        Vec3 motion = this.getDeltaMovement();
        double speed = config.velocity + this.accel;
        Vec3 from = this.position();
        Vec3 to = from.add(motion.scale(speed));

        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 entityTo = blockHit == null ? to : blockHit.getLocation();

        Entity hit = config.impactsEntities ? findEntity(from, entityTo, config) : null;
        if (hit != null) {
            Optional<Vec3> intercept = hit.getBoundingBox().inflate(0.3D).clip(from, entityTo);
            if (intercept.isPresent()) {
                Vec3 at = intercept.get();
                this.setPos(at);
                if (canImpactEntity(hit)) {
                    this.detonate(hit, at);
                    return;
                }
                /* Original: an entity hit in the first ticks is ignored and the rocket flies on. */
                this.setPos(from);
            }
        }

        if (blockHit != null) {
            Vec3 at = blockHit.getLocation();
            if (config.impactEffect == ImpactEffect.ROCKET_MICRO) {
                Direction face = blockHit.getDirection();
                at = at.add(face.getStepX() * 0.25D, face.getStepY() * 0.25D, face.getStepZ() * 0.25D);
            }
            this.setPos(at);
            this.detonate(null, at);
            return;
        }

        this.setPos(to);
        this.updateFlight(config);
    }

    /** Nearest entity whose 0.3-inflated hitbox crosses the flight segment, like {@code EntityThrowableNT}. */
    private Entity findEntity(Vec3 from, Vec3 to, BulletConfig config) {
        AABB box = this.getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0D);
        List<Entity> candidates = this.level().getEntities(this, box,
                entity -> entity.isAlive() && entity.isPickable() && !entity.isSpectator()
                        && (entity != this.getOwner() || this.age >= config.selfDamageDelay));
        Entity nearest = null;
        double nearestDistance = 0D;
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

    /**
     * {@code if(mop.typeOfHit == ENTITY && bullet.ticksExisted < 3) return;} for the standard
     * rockets; the micro rocket only ignores the thrower in that window.
     */
    private boolean canImpactEntity(Entity hit) {
        if (this.age >= 3) return true;
        BulletConfig config = getBulletConfig();
        if (config == null) return true;
        if (config.impactEffect == ImpactEffect.ROCKET_MICRO) return hit != this.getOwner();
        return false;
    }

    /** Original rocket {@code onUpdate} lambdas, applied after movement like the MK4 did. */
    private void updateFlight(BulletConfig config) {
        if (config.rocketMaxAccel > 0F && this.accel < config.rocketMaxAccel) {
            this.accel = Math.min(config.rocketMaxAccel, this.accel + ACCEL_STEP);
        }
        if (config.guidance == Guidance.AIM) this.steerToCrosshair();
        this.steerToLockon();
    }

    /** {@code XFactoryRocket.steeringAccelerate}: turn the current heading toward the look ray. */
    private void steerToCrosshair() {
        if (!(this.getOwner() instanceof Player player)) return;
        if (this.distanceToSqr(player) > 100D * 100D) return;
        /* Library.rayTrace used mopOnMiss=true, so a miss still yields the 200 block end point. */
        HitResult hit = player.pick(200D, 1.0F, false);
        if (hit == null) return;
        Vec3 target = hit.getLocation().subtract(this.position());
        if (target.length() < 3D) return;
        Vec3 motion = this.getDeltaMovement();
        double speed = motion.length();
        if (speed <= 0D) return;
        this.setDeltaMovement(target.normalize().scale(speed));
    }

    /** {@code EntityBulletBaseMK4.onUpdate} lock-on turn: {@code interp(motion, delta, min(0.005*t, 1))}. */
    private void steerToLockon() {
        if (this.lockonTargetId < 0 && this.lockonTarget == null) return;
        Entity target = this.lockonTarget;
        if (target == null && this.lockonTargetId >= 0) target = this.level().getEntity(this.lockonTargetId);
        if (target == null || !target.isAlive() || target.isRemoved()) {
            this.lockonTarget = null;
            this.lockonTargetId = -1;
            return;
        }
        this.lockonTarget = target;
        this.lockonTargetId = target.getId();
        Vec3 motion = this.getDeltaMovement();
        double velocity = motion.length();
        if (velocity <= 0D) return;
        Vec3 delta = new Vec3(target.getX() - this.getX(),
                target.getY() + target.getBbHeight() / 2D - this.getY(), target.getZ() - this.getZ());
        float turn = Math.min(LOCKON_TURN * this.age, 1F);
        Vec3 turned = new Vec3(motion.x + (delta.x - motion.x) * turn,
                motion.y + (delta.y - motion.y) * turn,
                motion.z + (delta.z - motion.z) * turn).normalize().scale(velocity);
        this.setDeltaMovement(turned);
    }

    /** Applies the loaded impact lambda at {@code at}; the original {@code onImpact} path. */
    public void impact(Entity hit, Vec3 at) {
        this.setPos(at);
        this.detonate(hit, at);
    }

    /** Applies the loaded impact lambda for a block hit; the original {@code onImpact} block path. */
    public void impactBlock(BlockHitResult hit) {
        Vec3 at = hit.getLocation();
        BulletConfig config = getBulletConfig();
        if (config != null && config.impactEffect == ImpactEffect.ROCKET_MICRO) {
            Direction face = hit.getDirection();
            at = at.add(face.getStepX() * 0.25D, face.getStepY() * 0.25D, face.getStepZ() * 0.25D);
        }
        this.setPos(at);
        this.detonate(null, at);
    }

    private void detonate(Entity hit, Vec3 at) {
        BulletConfig config = getBulletConfig();
        if (config == null) {
            this.discard();
            return;
        }
        LivingEntity thrower = this.getOwner() instanceof LivingEntity living ? living : null;
        switch (config.impactEffect) {
            case ROCKET_HE -> this.standardExplode(thrower, at, 5F);
            case ROCKET_HEAT -> {
                this.standardExplode(thrower, at, 3.5F);
                this.directDamage(hit, thrower);
            }
            case ROCKET_DEMO -> {
                GrenadeExplosion.destroyBlocks(this.level(), at.x, at.y, at.z, 5F);
                this.standardExplode(thrower, at, 5F);
            }
            case ROCKET_INC -> this.spawnLingeringFire(thrower, at, false, 300);
            case ROCKET_PHOSPHORUS -> this.spawnLingeringFire(thrower, at, true, 600);
            case ROCKET_MICRO -> GrenadeExplosion.tinyExplode(this.level(), thrower, at.x, at.y, at.z, 1.5F,
                    this.damage);
            default -> { }
        }
        this.discard();
    }

    /** {@code Lego.standardExplode(bullet, mop, range)}: {@code EntityProcessorCrossSmooth(1, damage)}. */
    private void standardExplode(LivingEntity thrower, Vec3 at, float range) {
        GrenadeExplosion.explode(this.level(), thrower, at.x, at.y, at.z, range, this.damage);
    }

    /** {@code LAMBDA_STANDARD_EXPLODE_HEAT}: the explosion plus {@code bullet.damage * 3F}. */
    private void directDamage(Entity hit, LivingEntity thrower) {
        if (hit == null || hit == thrower || this.level().isClientSide) return;
        DamageSource source = this.level().damageSources().explosion(null, thrower);
        /* The original attackEntityFromNT bypassed the 20 tick hurt immunity; clear it so the
           direct hit stacks on top of the explosion instead of being reduced to the difference. */
        if (hit instanceof LivingEntity living) living.invulnerableTime = 0;
        hit.hurt(source, this.damage * 3F);
    }

    /** {@code spawnFire}: 3 block explosion, a lingering fire entity and nearby flammable blocks set alight. */
    private void spawnLingeringFire(LivingEntity thrower, Vec3 at, boolean phosphorus, int duration) {
        this.standardExplode(thrower, at, 3F);
        if (this.level().isClientSide) return;
        LingeringFireEntity fire = new LingeringFireEntity(this.level())
                .setArea(6F, 2F)
                .setDuration(duration)
                .setType(phosphorus ? LingeringFireEntity.TYPE_PHOSPHORUS : LingeringFireEntity.TYPE_DIESEL);
        fire.setPos(at.x, at.y, at.z);
        this.level().addFreshEntity(fire);
        BlockPos origin = BlockPos.containing(at);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!this.level().getBlockState(pos).isAir()) continue;
                    for (Direction direction : Direction.values()) {
                        BlockPos neighbour = pos.relative(direction);
                        BlockState state = this.level().getBlockState(neighbour);
                        if (state.isFlammable(this.level(), neighbour, direction.getOpposite())) {
                            this.level().setBlockAndUpdate(pos, BaseFireBlock.getState(this.level(), pos));
                            break;
                        }
                    }
                }
            }
        }
    }

    private void spawnTrail() {
        if (this.tickCount % 2 != 0) return;
        Vec3 motion = this.getDeltaMovement().normalize();
        this.level().addParticle(ParticleTypes.FLAME, this.getX() - motion.x * 0.5D,
                this.getY() - motion.y * 0.5D, this.getZ() - motion.z * 0.5D,
                -motion.x * 0.05D, -motion.y * 0.05D, -motion.z * 0.05D);
        this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(),
                -motion.x * 0.1D, -motion.y * 0.1D, -motion.z * 0.1D);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("bullet", this.entityData.get(DATA_BULLET_ID));
        tag.putFloat("damage", this.damage);
        tag.putInt("life", this.life);
        tag.putInt("age", this.age);
        tag.putDouble("accel", this.accel);
        tag.putInt("lockon", this.lockonTargetId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BULLET_ID, tag.getInt("bullet"));
        this.damage = tag.getFloat("damage");
        int savedLife = tag.getInt("life");
        this.life = savedLife <= 0 ? 300 : savedLife;
        this.age = tag.getInt("age");
        this.accel = tag.getDouble("accel");
        this.lockonTargetId = tag.getInt("lockon");
        this.lockonTarget = null;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
