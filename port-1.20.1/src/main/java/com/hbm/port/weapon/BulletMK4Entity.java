package com.hbm.port.weapon;

import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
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
    private boolean stuck;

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

    /**
     * Original turret constructor
     * {@code EntityBulletBaseMK4(World, BulletConfig, float, float, float yaw, float pitch)}: the
     * angles are radians and the pitch is negated like in the original, and there is no thrower.
     * The caller positions the projectile at the muzzle before it flies.
     */
    public BulletMK4Entity(Level level, BulletConfig config, float damage, float spread, float yaw,
            float pitch) {
        this(Guns2Registration.BULLET_MK4.get(), level);
        this.setBulletConfig(config);
        this.damage = damage;
        this.life = config.expires;
        Vec3 direction = new Vec3(-Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch),
                Math.cos(yaw) * Math.cos(pitch));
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
        if (this.stuck) {
            /* XFactoryTool.LAMBDA_HOOK: the grapple stayed planted at the block face. */
            return;
        }
        if (this.level().isClientSide) {
            if (config.blackPowder && this.tickCount == 1) this.spawnPowderSmoke();
            this.spawnTrail();
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        /* XFactoryAccelerator.breakInPath: the coilgun rounds destroy low-hardness blocks they pass. */
        if (!this.level().isClientSide && config.breakThreshold > 0F) {
            this.breakPath(from, motion, config.breakThreshold);
        }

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
        BulletConfig config = getBulletConfig();
        if (config != null && config.flamer != BulletConfig.FlamerType.NONE) {
            boolean balefire = config.flamer == BulletConfig.FlamerType.BALEFIRE;
            this.level().addParticle(balefire ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                    this.getX(), this.getY() - 0.125D, this.getZ(), 0D, 0.01D, 0D);
            return;
        }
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
        /* XFactory75Bolt.LAMBDA_TINY_EXPLODE ignores the shooter for the first three ticks. */
        if (config.impactEffect == BulletConfig.ImpactEffect.B75_TINY && hit == this.getOwner()
                && this.tickCount < 3) {
            return false;
        }
        /* XFactoryFolly.LAMBDA_NUKE_IMPACT: any entity hit during the first two ticks is ignored. */
        if (config.impactEffect == BulletConfig.ImpactEffect.FOLLY_NUKE && this.tickCount < 2) {
            return false;
        }
        /* Every XFactoryCatapult nuke lambda returns on a self-hit during the first three ticks. */
        if (isNukeImpact(config.impactEffect) && hit == this.getOwner()
                && this.tickCount < (config.impactEffect == BulletConfig.ImpactEffect.FOLLY_NUKE ? 2 : 3)) {
            return false;
        }
        switch (config.impactEffect) {
            case EXPLODE, TINY_EXPLODE -> {
                this.setPos(hitVec);
                this.explode(config.impactEffect == BulletConfig.ImpactEffect.TINY_EXPLODE ? 1.5F : 2F);
                return true;
            }
            case BMG50_HE -> {
                this.setPos(hitVec);
                this.explode(2F);
                return true;
            }
            case G40_HE, G40_DEMO -> {
                this.setPos(hitVec);
                this.explode(5F);
                return true;
            }
            case G40_HEAT -> {
                this.setPos(hitVec);
                if (!this.level().isClientSide) {
                    DamageSource source = this.level().damageSources().thrown(this, this.getOwner());
                    hit.hurt(source, this.damage * 3F);
                }
                this.explode(3.5F);
                return true;
            }
            case G40_INC -> {
                this.setPos(hitVec);
                this.explode(3F);
                this.spawnLingeringFire(hitVec, 5F, 2F, 200, LingeringFireEntity.TYPE_DIESEL);
                return true;
            }
            case G40_PHOSPHORUS -> {
                this.setPos(hitVec);
                this.explode(3F);
                this.spawnLingeringFire(hitVec, 5F, 2F, 400, LingeringFireEntity.TYPE_PHOSPHORUS);
                return true;
            }
            case CT_MORTAR -> {
                this.setPos(hitVec);
                this.explode(5F);
                return true;
            }
            case CT_MORTAR_CHARGE -> {
                this.setPos(hitVec);
                this.explode(15F);
                return true;
            }
            case EQUESTRIAN_BOXCAR, EQUESTRIAN_TORPEDO, EQUESTRIAN_BOAT, EQUESTRIAN_BUILDING -> {
                /* Boxcar/Torpedo/DuchessGambit are ported by mobs2; EntityBuilding stays inert. */
                com.hbm.port.entity.mob2.Mob2Vehicles.equestrianImpact(this.level(), config.impactEffect, hitVec);
                this.discard();
                return true;
            }
            case B75_TINY -> {
                this.setPos(hitVec);
                this.explode(2F);
                return true;
            }
            case B75_STANDARD -> {
                this.setPos(hitVec);
                this.explode(5F);
                return true;
            }
            case DAYBREAKER_DIESEL -> {
                this.setPos(hitVec);
                this.explode(5F);
                this.spawnLingeringFire(hitVec, 6F, 2F, 200, LingeringFireEntity.TYPE_DIESEL);
                return true;
            }
            case DAYBREAKER_GAS -> {
                this.setPos(hitVec);
                this.explode(5F);
                return true;
            }
            case DAYBREAKER_NAPALM -> {
                this.setPos(hitVec);
                this.explode(7.5F);
                this.spawnLingeringFire(hitVec, 6F, 2F, 300, LingeringFireEntity.TYPE_DIESEL);
                return true;
            }
            case DAYBREAKER_BALEFIRE -> {
                this.setPos(hitVec);
                this.explode(5F);
                this.spawnLingeringFire(hitVec, 7.5F, 2.5F, 400, LingeringFireEntity.TYPE_BALEFIRE);
                return true;
            }
            case SHELL_STANDARD, SHELL_EXPLOSIVE, NUKE_STANDARD, NUKE_DEMO, NUKE_HIGH, NUKE_TINYTOT,
                    NUKE_HIVE, NUKE_BALEFIRE, SUBMUNITION, FOLLY_NUKE -> {
                this.setPos(hitVec);
                this.applySliceImpact(hitVec, config);
                return true;
            }
            default -> { }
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
        if (config.impactEffect == BulletConfig.ImpactEffect.IGNITE
                || config.impactEffect == BulletConfig.ImpactEffect.FIREEXT_WATER
                || config.impactEffect == BulletConfig.ImpactEffect.FIREEXT_FOAM
                || config.impactEffect == BulletConfig.ImpactEffect.FIREEXT_SAND) {
            if (!this.level().isClientSide) {
                if (config.impactEffect == BulletConfig.ImpactEffect.IGNITE) {
                    if (hit instanceof LivingEntity living) {
                        living.setRemainingFireTicks(Math.max(living.getRemainingFireTicks(), 200));
                    }
                } else {
                    hit.clearFire();
                }
            }
        } else if (!this.level().isClientSide && hit instanceof LivingEntity living) {
            if (config.flamer == BulletConfig.FlamerType.BALEFIRE) {
                living.setRemainingFireTicks(Math.max(living.getRemainingFireTicks(), 200));
            } else if (config.flamer != BulletConfig.FlamerType.NONE) {
                living.setRemainingFireTicks(Math.max(living.getRemainingFireTicks(), 100));
            }
        }
        if (!this.level().isClientSide && hit instanceof LivingEntity living) {
            if (config.impactEffect == BulletConfig.ImpactEffect.PHOSPHORUS) living.setSecondsOnFire(15);
            if (config.impactEffect == BulletConfig.ImpactEffect.ANTHRAX) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 15 * 20, 1));
            }
        }
        return !config.doesPenetrate || this.damage < 0F;
    }

    /** {@code XFactoryTurret}/{@code XFactoryCatapult}/{@code XFactoryFolly} impact lambdas. */
    private void applySliceImpact(Vec3 at, BulletConfig config) {
        if (this.level().isClientSide) {
            this.discard();
            return;
        }
        LivingEntity thrower = this.getOwner() instanceof LivingEntity living ? living : null;
        switch (config.impactEffect) {
            case SHELL_STANDARD -> Guns8Impacts.shellStandard(this.level(), thrower, at, this.damage);
            case SHELL_EXPLOSIVE -> Guns8Impacts.shellExplosive(this.level(), thrower, at, this.damage);
            case NUKE_STANDARD -> Guns8Impacts.nukeStandard(this.level(), thrower, at, this.damage);
            case NUKE_DEMO -> Guns8Impacts.nukeDemo(this.level(), thrower, at, this.damage);
            case NUKE_HIGH -> Guns8Impacts.nukeHigh(this.level(), at);
            case NUKE_TINYTOT -> Guns8Impacts.nukeTinytot(this.level(), thrower, at, this.damage);
            case NUKE_HIVE -> Guns8Impacts.nukeHive(this.level(), thrower, at, this.damage);
            case NUKE_BALEFIRE -> Guns8Impacts.nukeBalefire(this.level(), thrower, at, this.damage);
            case SUBMUNITION -> Guns8Impacts.submunition(this.level(), thrower, at, this.damage);
            case FOLLY_NUKE -> Guns8Impacts.follyNuke(this.level(), at);
            default -> { }
        }
        this.discard();
    }

    /** The nuke lambdas that skip a self-hit during their first ticks. */
    private static boolean isNukeImpact(BulletConfig.ImpactEffect effect) {
        return effect == BulletConfig.ImpactEffect.NUKE_STANDARD
                || effect == BulletConfig.ImpactEffect.NUKE_DEMO
                || effect == BulletConfig.ImpactEffect.NUKE_HIGH
                || effect == BulletConfig.ImpactEffect.NUKE_TINYTOT
                || effect == BulletConfig.ImpactEffect.NUKE_HIVE
                || effect == BulletConfig.ImpactEffect.NUKE_BALEFIRE
                || effect == BulletConfig.ImpactEffect.FOLLY_NUKE;
    }

    /** Stops, ricochets or explodes the projectile on this block hit. */
    private void hitBlock(BlockHitResult hit, BulletConfig config) {
        /* EntityBulletBaseMK4.onImpact: a corrupted round hitting a meta-15 red brick builds its shaft first. */
        if (config.corrupted && this.level() instanceof net.minecraft.server.level.ServerLevel server) {
            com.hbm.port.block.jungle.RedBrick.corruptedImpact(server, hit);
        }
        switch (config.impactEffect) {
            case EXPLODE, TINY_EXPLODE -> {
                this.setPos(hit.getLocation());
                this.explode(config.impactEffect == BulletConfig.ImpactEffect.TINY_EXPLODE ? 1.5F : 2F);
                return;
            }
            case BMG50_HE -> {
                this.setPos(hit.getLocation());
                this.explode(2F);
                return;
            }
            case G40_HE, G40_DEMO -> {
                this.setPos(hit.getLocation());
                this.explode(5F);
                return;
            }
            case G40_HEAT -> {
                this.setPos(hit.getLocation());
                this.explode(3.5F);
                return;
            }
            case G40_INC -> {
                this.setPos(hit.getLocation());
                this.explode(3F);
                this.spawnLingeringFire(hit.getLocation(), 5F, 2F, 200, LingeringFireEntity.TYPE_DIESEL);
                return;
            }
            case G40_PHOSPHORUS -> {
                this.setPos(hit.getLocation());
                this.explode(3F);
                this.spawnLingeringFire(hit.getLocation(), 5F, 2F, 400, LingeringFireEntity.TYPE_PHOSPHORUS);
                return;
            }
            case CT_HOOK -> {
                Vec3 at = hit.getLocation();
                this.setPos(at.x, at.y, at.z);
                this.setDeltaMovement(Vec3.ZERO);
                this.stuck = true;
                return;
            }
            case CT_MORTAR -> {
                this.setPos(hit.getLocation());
                this.explode(5F);
                return;
            }
            case CT_MORTAR_CHARGE -> {
                this.setPos(hit.getLocation());
                this.explode(15F);
                return;
            }
            case EQUESTRIAN_BOXCAR, EQUESTRIAN_TORPEDO, EQUESTRIAN_BOAT, EQUESTRIAN_BUILDING -> {
                com.hbm.port.entity.mob2.Mob2Vehicles.equestrianImpact(this.level(), config.impactEffect,
                        hit.getLocation());
                this.discard();
                return;
            }
            case FIREEXT_WATER -> {
                if (!this.level().isClientSide) {
                    BlockPos origin = hit.getBlockPos();
                    for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = origin.offset(dx, dy, dz);
                        BlockState s = this.level().getBlockState(p);
                        if (s.is(net.minecraft.world.level.block.Blocks.FIRE)
                                || s.is(net.minecraft.world.level.block.Blocks.SOUL_FIRE)) {
                            this.level().removeBlock(p, false);
                        }
                    }
                }
                this.discard();
                return;
            }
            case FIREEXT_FOAM, FIREEXT_SAND -> {
                /* Foam/sand layer placement and IRepairable block entities are unported. */
                this.discard();
                return;
            }
            case B75_TINY -> {
                this.setPos(hit.getLocation());
                this.explode(2F);
                return;
            }
            case B75_STANDARD -> {
                this.setPos(hit.getLocation());
                this.explode(5F);
                return;
            }
            case DAYBREAKER_DIESEL -> {
                this.setPos(hit.getLocation());
                this.explode(5F);
                this.spawnLingeringFire(hit.getLocation(), 6F, 2F, 200, LingeringFireEntity.TYPE_DIESEL);
                return;
            }
            case DAYBREAKER_GAS -> {
                this.setPos(hit.getLocation());
                this.explode(5F);
                return;
            }
            case DAYBREAKER_NAPALM -> {
                this.setPos(hit.getLocation());
                this.explode(7.5F);
                this.spawnLingeringFire(hit.getLocation(), 6F, 2F, 300, LingeringFireEntity.TYPE_DIESEL);
                return;
            }
            case DAYBREAKER_BALEFIRE -> {
                this.setPos(hit.getLocation());
                this.explode(5F);
                this.spawnLingeringFire(hit.getLocation(), 7.5F, 2.5F, 400, LingeringFireEntity.TYPE_BALEFIRE);
                return;
            }
            case SHELL_STANDARD, SHELL_EXPLOSIVE, NUKE_STANDARD, NUKE_DEMO, NUKE_HIGH, NUKE_TINYTOT,
                    NUKE_HIVE, NUKE_BALEFIRE, SUBMUNITION, FOLLY_NUKE -> {
                this.setPos(hit.getLocation());
                this.applySliceImpact(hit.getLocation(), config);
                return;
            }
            default -> { }
        }
        if (config.flamer != BulletConfig.FlamerType.NONE) {
            this.flamerBlockImpact(hit, config);
            this.discard();
            return;
        }
        com.hbm.port.block.deco2.Deco2PropsRegistration.breakScreen(level(), hit.getBlockPos());
        if (this.tryRicochet(hit, config)) return;
        this.discard();
    }

    /** {@code XFactoryFlamer.LAMBDA_LINGER_*}: ignite the block face or leave a lingering fire. */
    private void flamerBlockImpact(BlockHitResult hit, BulletConfig config) {
        Vec3 at = hit.getLocation();
        switch (config.flamer) {
            case DIESEL -> {
                if (!this.igniteBlock(hit)) this.spawnLingeringFire(at, 2F, 1F, 100, LingeringFireEntity.TYPE_DIESEL);
            }
            case GAS -> this.igniteBlock(hit);
            case NAPALM -> {
                if (!this.igniteBlock(hit)) this.spawnLingeringFire(at, 2.5F, 1F, 200, LingeringFireEntity.TYPE_DIESEL);
            }
            case BALEFIRE -> this.spawnLingeringFire(at, 3F, 1F, 300, LingeringFireEntity.TYPE_BALEFIRE);
            default -> { }
        }
    }

    /** {@code XFactoryFlamer.igniteIfPossible}: set the neighbouring block on fire if flammable. */
    private boolean igniteBlock(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        BlockPos adjacent = pos.relative(face);
        BlockState state = this.level().getBlockState(pos);
        if (state.isFlammable(this.level(), pos, face.getOpposite()) && this.level().isEmptyBlock(adjacent)) {
            this.level().setBlockAndUpdate(adjacent, BaseFireBlock.getState(this.level(), adjacent));
            return true;
        }
        return false;
    }

    /** {@code XFactoryFlamer.spawnFire}: one lingering fire if the area does not already hold one. */
    private void spawnLingeringFire(Vec3 at, float width, float height, int duration, int type) {
        if (this.level().isClientSide) return;
        AABB area = new AABB(at, at).inflate(width / 2D + 0.5D, height / 2D + 0.5D, width / 2D + 0.5D);
        if (!this.level().getEntitiesOfClass(LingeringFireEntity.class, area).isEmpty()) return;
        LingeringFireEntity fire = new LingeringFireEntity(this.level())
                .setArea(width, height).setDuration(duration).setType(type);
        fire.setPos(at.x, at.y, at.z);
        this.level().addFreshEntity(fire);
    }

    /** {@code XFactoryAccelerator.breakInPath}: destroy blocks whose hardness is below the threshold. */
    private void breakPath(Vec3 from, Vec3 motion, float threshold) {
        double length = Math.max(motion.length(), 0.1D);
        Vec3 direction = motion.normalize();
        for (double d = 0; d < length; d += 0.5D) {
            BlockPos pos = BlockPos.containing(from.x + direction.x * d, from.y + direction.y * d,
                    from.z + direction.z * d);
            BlockState state = this.level().getBlockState(pos);
            float hardness = state.getDestroySpeed(this.level(), pos);
            if (!state.isAir() && hardness >= 0F && hardness < threshold) {
                this.level().destroyBlock(pos, false);
            }
        }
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
        tag.putBoolean("stuck", this.stuck);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_BULLET_ID, tag.getInt("bullet"));
        this.damage = tag.getFloat("damage");
        int savedLife = tag.getInt("life");
        this.life = savedLife <= 0 ? 30 : savedLife;
        this.ricochets = tag.getInt("ricochets");
        this.stuck = tag.getBoolean("stuck");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
