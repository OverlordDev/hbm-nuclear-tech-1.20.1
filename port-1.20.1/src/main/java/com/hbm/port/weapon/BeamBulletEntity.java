package com.hbm.port.weapon;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import com.hbm.port.HbmPort;
import com.hbm.port.radiation.EntityRadiation;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Port of {@code com.hbm.entity.projectile.EntityBulletBeamBase}, the instantaneous hitscan beam the
 * Sedna energy weapons fire.
 *
 * <p>The original was a pseudo-entity: its constructor computed a 250 block heading from the
 * shooter's perturbed yaw/pitch, ran the whole block/entity hitscan immediately and only then was
 * spawned for the visual tracer. This port keeps that order: the entity scans on construction, applies
 * {@link BulletConfig.BeamImpact} plus the registered config, and then lives for the original
 * {@code config.expires} ticks as render data only. It does not move.</p>
 *
 * <p>Flight values are the original ones: 0 spread on every energy config, a 250 block scan, a 300
 * block block-clip cap (identical to the 250 block heading here) and a 0.5 hitbox. Penetration hits
 * every intersecting entity and then still applies the block impact, exactly like the original;
 * non-penetrating beams replace the block hit with the nearest entity hit.</p>
 *
 * <p>Render data: {@link #getBeamLength()} plus the synced yaw/pitch. No renderer is registered for
 * this entity type, so it is a deliberate no-op renderer; the port has no 3D beam renderer and the
 * original renderer lived in the unported client proxy.</p>
 */
public class BeamBulletEntity extends Projectile {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** Original {@code EntityMappings}: {@code addEntity(EntityBulletBeamBase.class, "entity_beam_mk4", 250, false)}. */
    public static final RegistryObject<EntityType<BeamBulletEntity>> BEAM_BULLET = ENTITY_TYPES.register("entity_beam_mk4",
            () -> EntityType.Builder.<BeamBulletEntity>of(BeamBulletEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("entity_beam_mk4"));

    private static final EntityDataAccessor<Integer> DATA_BULLET_ID =
            SynchedEntityData.defineId(BeamBulletEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BEAM_LENGTH =
            SynchedEntityData.defineId(BeamBulletEntity.class, EntityDataSerializers.FLOAT);

    /** Original {@code double range = 250D}. */
    public static final double RANGE = 250D;
    /** Original render distance weight; Forge maps it to the entity tracking range. */
    public static final int TRACKING_RANGE = 10;

    private float damage;
    private int life = 30;
    private double headingX;
    private double headingY;
    private double headingZ;

    public BeamBulletEntity(EntityType<? extends BeamBulletEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /**
     * {@code EntityBulletBeamBase(EntityLivingBase, BulletConfig, float, float, double, double, double)}:
     * perturb yaw/pitch by {@code angularInaccuracy}, offset the muzzle, compute the heading and
     * hitscan immediately.
     */
    public BeamBulletEntity(Level level, LivingEntity thrower, BulletConfig config, float damage, float angularInaccuracy,
            double sideOffset, double heightOffset, double frontOffset) {
        this(BEAM_BULLET.get(), level);
        this.setOwner(thrower);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;

        float yaw = thrower.getYRot() + (float) this.random.nextGaussian() * angularInaccuracy;
        float pitch = thrower.getXRot() + (float) this.random.nextGaussian() * angularInaccuracy;
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.yRotO = yaw;
        this.xRotO = pitch;

        /* 1.7.10 Vec3.rotateAroundX/Y took radians; Vec3.xRot/yRot take degrees. */
        Vec3 offset = new Vec3(sideOffset, heightOffset, frontOffset).xRot(-pitch).yRot(-yaw);
        this.setPos(thrower.getX() + offset.x, thrower.getY() + thrower.getEyeHeight() + offset.y,
                thrower.getZ() + offset.z);

        this.setRotations(yaw, pitch);
        this.performHitscan(RANGE);
        if (config.beamImpact == BulletConfig.BeamImpact.FOLLY) this.follyBeam();
    }

    /**
     * Bare beam used by the tesla cannon's chain lightning: position and aim are set by the caller
     * before {@link #performHitscan(double)}, matching {@code LAMBDA_LIGHTNING_SPLIT}.
     */
    public BeamBulletEntity(Level level, LivingEntity thrower, BulletConfig config, float damage) {
        this(BEAM_BULLET.get(), level);
        if (thrower != null) this.setOwner(thrower);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;
    }

    /** {@code setRotationsFromVector}: point the beam at {@code delta}, then hitscan that range. */
    public void setRotationsFromVector(Vec3 delta) {
        double length = delta.length();
        if (length <= 0D) return;
        float pitch = (float) (-Math.asin(delta.y / length) * 180D / Math.PI);
        float yaw = (float) (-Math.atan2(delta.x, delta.z) * 180D / Math.PI);
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.yRotO = yaw;
        this.xRotO = pitch;
        this.setRotations(yaw, pitch);
    }

    private void setRotations(float yaw, float pitch) {
        double yawRad = yaw / 180D * Math.PI;
        double pitchRad = pitch / 180D * Math.PI;
        this.headingX = -Math.sin(yawRad) * Math.cos(pitchRad);
        this.headingY = -Math.sin(pitchRad);
        this.headingZ = Math.cos(yawRad) * Math.cos(pitchRad);
    }

    /**
     * Port of {@code performHitscanExternal(range)} / the constructor's fixed 250 block scan: block
     * clip first, then entity intercepts, then the impact lambdas.
     */
    public void performHitscan(double range) {
        BulletConfig config = this.getBulletConfig();
        if (config == null) return;
        Vec3 from = this.position();
        Vec3 to = from.add(this.headingX * range, this.headingY * range, this.headingZ * range);
        BlockHitResult blockHit = config.isSpectral ? null
                : this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit != null && blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 entityTo = blockHit == null ? to : blockHit.getLocation();

        boolean impacted = false;
        double beamLength = range;

        if (!this.level().isClientSide && config.impactsEntities) {
            Entity nearest = null;
            Vec3 nearestHit = null;
            double nearestDistance = 0D;
            AABB box = this.getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0D);
            List<Entity> candidates = this.level().getEntities(this, box,
                    entity -> entity.isAlive() && entity.isPickable() && !entity.isSpectator()
                            && entity != this.getOwner() && !(entity instanceof BeamBulletEntity)
                            && !(entity instanceof LingeringFireEntity));
            for (Entity candidate : candidates) {
                Optional<Vec3> intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, entityTo);
                if (intercept.isEmpty()) continue;
                double distance = from.distanceTo(intercept.get());
                if (config.doesPenetrate) {
                    this.applyEntityImpact(candidate, intercept.get(), config);
                    impacted = true;
                } else if (distance < nearestDistance || nearestDistance == 0D) {
                    nearest = candidate;
                    nearestHit = intercept.get();
                    nearestDistance = distance;
                }
            }
            if (!config.doesPenetrate && nearest != null) {
                this.applyEntityImpact(nearest, nearestHit, config);
                beamLength = nearestDistance;
                blockHit = null;
                impacted = true;
            }
        }

        if (blockHit != null) {
            this.applyBlockImpact(blockHit, config);
            beamLength = from.distanceTo(blockHit.getLocation());
            impacted = true;
        }
        if (impacted) this.setBeamLength((float) beamLength);
        else this.setBeamLength((float) range);
    }

    private void applyEntityImpact(Entity entity, Vec3 hitVec, BulletConfig config) {
        if (config.shredderSubmunition != null) {
            this.shredderSubmunitions(hitVec, new Vec3(-this.headingX, -this.headingY, -this.headingZ), config);
            return;
        }
        switch (config.beamImpact) {
            case LIGHTNING -> {
                this.lightningExplosion(hitVec);
                this.applyLightningPotion(entity);
            }
            case LIGHTNING_SPLIT -> {
                this.lightningExplosion(hitVec);
                this.applyLightningPotion(entity);
                this.chainLightning(entity, hitVec);
            }
            case FIRE -> {
                this.standardEntityImpact(entity, config);
                if (entity instanceof LivingEntity living) living.setSecondsOnFire(5);
            }
            case ROCKET_LASER -> this.laserExplosion(hitVec);
            case FOLLY -> { }
            case BLACK -> {
                this.standardEntityImpact(entity, config);
                if (!this.level().isClientSide && entity instanceof LivingEntity living) {
                    living.setRemainingFireTicks(Math.max(living.getRemainingFireTicks(), 200));
                }
            }
            default -> this.standardEntityImpact(entity, config);
        }
    }

    private void applyBlockImpact(BlockHitResult hit, BulletConfig config) {
        /* EntityBulletBeamBase.onImpact: a corrupted beam hitting a meta-15 red brick builds its shaft first. */
        if (config.corrupted && this.level() instanceof net.minecraft.server.level.ServerLevel server) {
            com.hbm.port.block.jungle.RedBrick.corruptedImpact(server, hit);
        }
        if (config.shredderSubmunition != null) {
            Direction face = hit.getDirection();
            this.shredderSubmunitions(hit.getLocation(), new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()), config);
            return;
        }
        switch (config.beamImpact) {
            case LIGHTNING, LIGHTNING_SPLIT -> {
                Vec3 point = hit.getLocation();
                Direction face = hit.getDirection();
                this.lightningExplosion(point.add(face.getStepX() * 0.5D, face.getStepY() * 0.5D, face.getStepZ() * 0.5D));
            }
            case FIRE -> this.fireBlockImpact(hit);
            case ROCKET_LASER -> {
                Direction face = hit.getDirection();
                Vec3 point = hit.getLocation().add(face.getStepX() * 0.5D, face.getStepY() * 0.5D,
                        face.getStepZ() * 0.5D);
                this.laserExplosion(point);
            }
            case FOLLY -> { }
            case BLACK -> {
                if (!this.level().isClientSide) {
                    LingeringFireEntity fire = new LingeringFireEntity(this.level())
                            .setArea(7.5F, 2F).setDuration(200).setType(LingeringFireEntity.TYPE_BLACK);
                    fire.setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
                    this.level().addFreshEntity(fire);
                }
            }
            default -> { }
        }
    }

    /**
     * {@code XFactory12ga.makeShredderConfig} beam impact: spawns the original submunition count
     * around the hit point with damage {@code beam.damage * submunition.damageMult}. The original
     * 0.75-block LASER splash and pulse particles are approximated by the submunition spread.
     */
    private void shredderSubmunitions(Vec3 at, Vec3 baseDirection, BulletConfig config) {
        if (this.level().isClientSide) return;
        BulletConfig sub = config.shredderSubmunition;
        int count = sub.projectilesMin;
        if (sub.projectilesMax > sub.projectilesMin) {
            count += this.random.nextInt(sub.projectilesMax - sub.projectilesMin + 1);
        }
        Vec3 dir = baseDirection.lengthSqr() < 1.0E-6D ? new Vec3(0, 1, 0) : baseDirection.normalize();
        for (int i = 0; i < count; i++) {
            Vec3 spreadDir = dir.add(this.random.nextGaussian() * 0.2D, this.random.nextGaussian() * 0.2D,
                    this.random.nextGaussian() * 0.2D).normalize();
            BulletMK4Entity bullet = new BulletMK4Entity(this.level(), sub, this.damage * sub.damageMult,
                    0.2F, 0F, 0F);
            bullet.setPos(at.x, at.y, at.z);
            bullet.setDeltaMovement(spreadDir.scale(sub.velocity));
            this.level().addFreshEntity(bullet);
        }
    }

    /** {@code BulletConfig.LAMBDA_STANDARD_BEAM_HIT}: damage living targets, no headshot roll. */
    private void standardEntityImpact(Entity entity, BulletConfig config) {
        if (this.level().isClientSide) return;
        if (entity instanceof LivingEntity living && living.getHealth() <= 0F) return;
        if (!(entity instanceof LivingEntity)) {
            entity.hurt(this.level().damageSources().thrown(this, this.getOwner()), this.damage);
            return;
        }
        LivingEntity living = (LivingEntity) entity;
        living.hurt(this.level().damageSources().thrown(this, this.getOwner()), this.damage);
        if (config.knockbackMult > 0F) {
            Vec3 direction = new Vec3(this.headingX, this.headingY, this.headingZ).normalize();
            living.knockback(config.knockbackMult, -direction.x, -direction.z);
        }
    }

    /** {@code XFactoryEnergy.LAMBDA_LIGHTNING_HIT}: 2 block fixed-damage explosion plus sound and particles. */
    private void lightningExplosion(Vec3 center) {
        if (this.level().isClientSide) return;
        double size = 4.0D;
        AABB box = new AABB(center, center).inflate(size + 1.0D);
        for (Entity entity : this.level().getEntities(this, box)) {
            if (!entity.isAlive()) continue;
            AABB target = entity.getBoundingBox();
            double xDist = center.x < target.minX ? target.minX - center.x
                    : center.x > target.maxX ? center.x - target.maxX : 0D;
            double yDist = center.y < target.minY ? target.minY - center.y
                    : center.y > target.maxY ? center.y - target.maxY : 0D;
            double zDist = center.z < target.minZ ? target.minZ - center.z
                    : center.z > target.maxZ ? center.z - target.maxZ : 0D;
            double distance = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist);
            double scaled = distance / size;
            if (scaled > 1.0D) continue;
            /* EntityProcessorCrossSmooth ignores targets with a block density below 0.125. */
            if (!this.hasLineOfSight(center, target.getCenter())) continue;
            float amount = (float) (this.damage * (1.0D - scaled));
            if (entity == this.getOwner()) amount *= 0.5F;
            if (amount > 0F) entity.hurt(this.level().damageSources().thrown(this, this.getOwner()), amount);
        }
        this.level().playSound(null, center.x, center.y, center.z, ufoBlast(), SoundSource.PLAYERS, 5.0F,
                0.9F + this.random.nextFloat() * 0.2F);
        this.level().playSound(null, center.x, center.y, center.z, SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 5.0F, 0.5F);
        for (int i = 0; i < 12; i++) {
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z,
                    this.random.nextGaussian() * 0.25D, this.random.nextGaussian() * 0.25D,
                    this.random.nextGaussian() * 0.25D);
        }
    }

    /** {@code XFactoryRocket.LAMBDA_LASER_HIT}: 1 block explosion, {@code ufoBlast} and plasma particles. */
    private void laserExplosion(Vec3 center) {
        if (this.level().isClientSide) return;
        LivingEntity thrower = this.getOwner() instanceof LivingEntity living ? living : null;
        GrenadeExplosion.explode(this.level(), thrower, center.x, center.y, center.z, 1F, this.damage);
        this.level().playSound(null, center.x, center.y, center.z, ufoBlast(), SoundSource.PLAYERS, 5.0F,
                0.6F + this.random.nextFloat() * 0.2F);
        float yaw = this.random.nextFloat() * 180F;
        for (int i = 0; i < 3; i++) {
            double pitch = Math.toRadians(-60F + 60F * i);
            double spread = Math.toRadians(yaw);
            double dx = Math.cos(pitch) * Math.sin(spread);
            double dy = Math.sin(pitch);
            double dz = Math.cos(pitch) * Math.cos(spread);
            for (int j = 0; j < 8; j++) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y, center.z,
                        dx * 0.15D + this.random.nextGaussian() * 0.02D,
                        dy * 0.15D + this.random.nextGaussian() * 0.02D,
                        dz * 0.15D + this.random.nextGaussian() * 0.02D);
            }
        }
    }

    private boolean hasLineOfSight(Vec3 from, Vec3 to) {
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS;
    }

    /**
     * {@code XFactoryFolly.LAMBDA_SM_UPDATE}: on its spawn tick the original beam carved a 3x3x3
     * tunnel every two blocks along its length and damaged every entity inside that volume, then
     * contaminated the shooter with 150 RAD. The port performs that scan once when the beam spawns;
     * the 50-tick plasma trail is replaced by the generic beam particles.
     */
    private void follyBeam() {
        if (this.level().isClientSide) return;
        Vec3 direction = new Vec3(this.headingX, this.headingY, this.headingZ).normalize();
        double length = Math.max(this.getBeamLength(), 1D);
        for (double distance = 1D; distance < length; distance += 2D) {
            BlockPos center = BlockPos.containing(this.getX() + direction.x * distance,
                    this.getY() + direction.y * distance, this.getZ() + direction.z * distance);
            for (int ix = center.getX() - 1; ix <= center.getX() + 1; ix++) {
                for (int iy = center.getY() - 1; iy <= center.getY() + 1; iy++) {
                    for (int iz = center.getZ() - 1; iz <= center.getZ() + 1; iz++) {
                        BlockPos pos = new BlockPos(ix, iy, iz);
                        if (this.level().isInWorldBounds(pos)) {
                            this.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
        AABB area = new AABB(this.position(), this.position().add(direction.scale(length))).inflate(2D);
        for (Entity entity : this.level().getEntities(this, area)) {
            if (entity == this.getOwner() || !entity.isAlive() || entity.isSpectator()) continue;
            entity.hurt(this.level().damageSources().thrown(this, this.getOwner()), this.damage);
        }
        if (this.getOwner() instanceof LivingEntity thrower
                && !(thrower instanceof Player player && player.isCreative())) {
            EntityRadiation.incrementRadiation(thrower, 150F);
        }
    }

    private void applyLightningPotion(Entity entity) {
        if (!(entity instanceof LivingEntity living) || this.level().isClientSide) return;
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 9));
        living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 9));
    }

    /** {@code XFactoryEnergy.LAMBDA_LIGHTNING_SPLIT}: chain to every other living target within 20 blocks. */
    private void chainLightning(Entity directHit, Vec3 center) {
        if (this.level().isClientSide) return;
        AABB area = new AABB(center, center).inflate(20.0D);
        List<LivingEntity> targets = this.level().getEntitiesOfClass(LivingEntity.class, area);
        Collections.shuffle(targets);
        for (LivingEntity target : targets) {
            if (target == this.getOwner() || target == directHit || target.getHealth() <= 0F) continue;
            Vec3 delta = new Vec3(target.getX() - center.x, target.getY() + target.getBbHeight() / 2D - center.y,
                    target.getZ() - center.z);
            if (delta.length() > 20D) continue;
            BeamBulletEntity sub = new BeamBulletEntity(this.level(), this.getThrower(),
                    Guns6Registration.TESLA_IR_SUB, this.damage * Guns6Registration.TESLA_IR_SUB.damageMult);
            sub.setPos(center.x, center.y, center.z);
            sub.setRotationsFromVector(delta);
            sub.performHitscan(delta.length());
            this.level().addFreshEntity(sub);
        }
    }

    /** {@code XFactoryEnergy.LAMBDA_IR_HIT}: ignite a flammable block face or leave diesel fire. */
    private void fireBlockImpact(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        BlockState state = this.level().getBlockState(pos);
        BlockPos adjacent = pos.relative(face);
        if (state.isFlammable(this.level(), pos, face.getOpposite()) && this.level().isEmptyBlock(adjacent)) {
            this.level().setBlockAndUpdate(adjacent, BaseFireBlock.getState(this.level(), adjacent));
            return;
        }
        if (!this.level().isClientSide) {
            LingeringFireEntity fire = new LingeringFireEntity(this.level()).setArea(2F, 1F).setDuration(100);
            fire.moveTo(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 0F, 0F);
            this.level().addFreshEntity(fire);
        }
    }

    private static SoundEvent ufoBlast() {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm:entity.ufoblast"));
    }

    public void setBulletConfig(BulletConfig config) { this.entityData.set(DATA_BULLET_ID, config.id); }

    public BulletConfig getBulletConfig() {
        int id = this.entityData.get(DATA_BULLET_ID);
        return id >= 0 && id < BulletConfig.CONFIGS.size() ? BulletConfig.CONFIGS.get(id) : null;
    }

    public float getDamage() { return damage; }
    public void setDamage(float damage) { this.damage = damage; }
    public int getLife() { return life; }
    public void setLife(int life) { this.life = life; }
    public float getBeamLength() { return this.entityData.get(DATA_BEAM_LENGTH); }
    public void setBeamLength(float beamLength) { this.entityData.set(DATA_BEAM_LENGTH, beamLength); }
    /** Original {@code thrower}. */
    public LivingEntity getThrower() { return this.getOwner() instanceof LivingEntity living ? living : null; }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BULLET_ID, 0);
        this.entityData.define(DATA_BEAM_LENGTH, 0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getBulletConfig() == null || this.tickCount > this.life) this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("bullet", this.entityData.get(DATA_BULLET_ID));
        tag.putFloat("damage", this.damage);
        tag.putInt("life", this.life);
        tag.putFloat("beamLength", this.getBeamLength());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BULLET_ID, tag.getInt("bullet"));
        this.damage = tag.getFloat("damage");
        int savedLife = tag.getInt("life");
        this.life = savedLife <= 0 ? 30 : savedLife;
        this.setBeamLength(tag.getFloat("beamLength"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
