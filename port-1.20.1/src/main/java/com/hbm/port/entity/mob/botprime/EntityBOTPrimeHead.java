package com.hbm.port.entity.mob.botprime;

import com.hbm.port.material.missing2.MissingItems2Registration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Port of {@code com.hbm.entity.mob.botprime.EntityBOTPrimeHead}, Balls-O-Tron Prime's head.
 *
 * <p>Original values kept: 3.0 x 3.0 hitbox (on the type), 1000 experience, 150 attack range,
 * 1.0 max speed, 0.006 fall speed, 0.15 movement speed, hurt-by and nearest-player (128) target
 * tasks, damage setting {@code dmgCooldown = 10}, the 74 body segments spawned on spawn with
 * part numbers 0-73, the every-6-tick regeneration (1 HP with a target, 4 HP unhit without),
 * the 30-tick head laser volley through non-solids, contact strength 1000, the waypoint flight
 * of {@code updateHeadMovement} (including the underground Y 10 hunt) and the death reward of a
 * {@code coin_worm} to every player within 200 blocks.</p>
 *
 * <p>Substitutions: {@code onSpawnWithEgg} becomes {@code finalizeSpawn}, which also covers
 * {@code /summon}; the boss achievement has no ported advancement and is dropped;
 * {@code EntityAINearestAttackableTargetNT} becomes a direct nearest-player scan every 20 ticks
 * (the port has no NT target goal); the boss bar is not ported.</p>
 */
public class EntityBOTPrimeHead extends EntityBOTPrimeBase {
    /** Segments spawned by {@code onSpawnWithEgg}: part numbers 0 to 73. */
    public static final int SEGMENT_COUNT = 74;
    private boolean segmentsSpawned;

    public EntityBOTPrimeHead(EntityType<? extends EntityBOTPrimeHead> type, Level level) {
        super(type, level);
        this.xpReward = 1000;
        this.wasNearGround = false;
        this.attackRange = 150.0D;
        this.maxSpeed = 1.0D;
        this.fallSpeed = 0.006D;
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return EntityBOTPrimeBase.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.15D);
    }

    @Override
    public boolean getIsHead() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (super.hurt(source, amount)) {
            this.dmgCooldown = 10;
            return true;
        }
        return false;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData data, CompoundTag tag) {
        setHeadID(getId());
        int x = Mth.floor(getX());
        int y = Mth.floor(getY());
        int z = Mth.floor(getZ());
        setPos(x, y, z);
        this.spawnPoint = new net.minecraft.core.BlockPos(x, y, z);
        spawnSegments();
        return super.finalizeSpawn(level, difficulty, spawnType, data, tag);
    }

    /** {@code onSpawnWithEgg}: 74 body segments at the head position, part numbers 0-73. */
    public void spawnSegments() {
        if (this.level().isClientSide || this.segmentsSpawned) return;
        this.segmentsSpawned = true;
        int x = Mth.floor(getX());
        int y = Mth.floor(getY());
        int z = Mth.floor(getZ());
        for (int i = 0; i < SEGMENT_COUNT; i++) {
            EntityBOTPrimeBody bodyPart = com.hbm.port.entity.mob.MobRegistration.BOT_BODY.get().create(this.level());
            bodyPart.setPartNumber(i);
            bodyPart.moveTo(x, y, z, getYRot(), getXRot());
            bodyPart.setHeadID(getId());
            this.level().addFreshEntity(bodyPart);
        }
        setPos(x, y, z);
        this.spawnPoint = new net.minecraft.core.BlockPos(x, y, z);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (this.tickCount % 20 == 0) {
            Player nearest = this.level().getNearestPlayer(getX(), getY(), getZ(), 128.0D,
                    player -> !player.isRemoved());
            if (nearest != null) setTarget(nearest);
        }
        updateEntityActionState();
        updateHeadMovement();
        if (getHealth() < getMaxHealth() && this.tickCount % 6 == 0) {
            if (this.targetedEntity != null) {
                heal(1.0F);
            } else if (this.recentlyHit == 0) {
                heal(4.0F);
            }
        }
        if (this.targetedEntity != null
                && this.targetedEntity.distanceToSqr(this) < this.attackRange * this.attackRange) {
            if (canEntityBeSeenThroughNonSolids(this.targetedEntity)) {
                this.attackCounter++;
                if (this.attackCounter == 30) {
                    laserAttack(this.targetedEntity, true);
                    this.attackCounter = 0;
                }
            } else {
                this.attackCounter = 0;
            }
        } else {
            this.attackCounter = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        double dx = getDeltaMovement().x;
        double dy = getDeltaMovement().y;
        double dz = getDeltaMovement().z;
        float horizontal = (float) Math.sqrt(dx * dx + dz * dz);
        this.yRotO = getYRot();
        setYRot((float) (Math.atan2(dx, dz) * 180.0D / Math.PI));
        this.xRotO = getXRot();
        setXRot((float) (Math.atan2(dy, horizontal) * 180.0D / Math.PI));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide) return;
        for (Player player : this.level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(200.0D))) {
            ItemStack coin = new ItemStack(MissingItems2Registration.item("coin_worm"));
            if (!player.getInventory().add(coin)) {
                player.drop(coin, false);
            }
        }
    }

    @Override
    public float getAttackStrength(Entity target) {
        return 1000F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("spawnX", this.spawnPoint.getX());
        tag.putInt("spawnY", this.spawnPoint.getY());
        tag.putInt("spawnZ", this.spawnPoint.getZ());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.spawnPoint = new net.minecraft.core.BlockPos(tag.getInt("spawnX"), tag.getInt("spawnY"),
                tag.getInt("spawnZ"));
    }

    protected void updateHeadMovement() {
        double deltaX = this.waypointX - getX();
        double deltaY = this.waypointY - getY();
        double deltaZ = this.waypointZ - getZ();
        double deltaSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
        if (this.courseChangeCooldown-- <= 0) {
            this.courseChangeCooldown += this.random.nextInt(5) + 2;
            deltaSq = Math.sqrt(deltaSq);
            var motion = getDeltaMovement();
            if (motion.x * motion.x + motion.y * motion.y + motion.z * motion.z < this.maxSpeed) {
                if (!isCourseTraversable()) {
                    deltaSq *= 8.0D;
                }
                double moverSpeed = getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
                if (deltaSq > 0) {
                    setDeltaMovement(motion.x + deltaX / deltaSq * moverSpeed,
                            motion.y + deltaY / deltaSq * moverSpeed,
                            motion.z + deltaZ / deltaSq * moverSpeed);
                }
            }
        }
        if (!isCourseTraversable()) {
            var motion = getDeltaMovement();
            setDeltaMovement(motion.x, motion.y - this.fallSpeed, motion.z);
        }
        if (this.dmgCooldown > 0) {
            this.dmgCooldown -= 1;
        }
        this.aggroCooldown -= 1;
        if (getTarget() != null) {
            if (this.aggroCooldown <= 0) {
                this.targetedEntity = getTarget();
                this.aggroCooldown = 20;
            }
        } else if (this.targetedEntity == null) {
            this.waypointX = this.spawnPoint.getX() - 50 + this.random.nextInt(100);
            this.waypointY = this.spawnPoint.getY() - 30 + this.random.nextInt(60);
            this.waypointZ = this.spawnPoint.getZ() - 50 + this.random.nextInt(100);
        }
        var motion = getDeltaMovement();
        setYRot(-(float) -(Math.atan2(motion.x, motion.z) * 180.0F / Math.PI));
        setXRot((float) -(Math.atan2(motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z))
                * 180.0D / Math.PI));
        if (this.targetedEntity != null
                && this.targetedEntity.distanceToSqr(this) < this.attackRange * this.attackRange) {
            if (this.wasNearGround || this.canFly) {
                this.waypointX = this.targetedEntity.getX();
                this.waypointY = this.targetedEntity.getY();
                this.waypointZ = this.targetedEntity.getZ();
                if (this.random.nextInt(80) == 0 && getY() > this.surfaceY && !isCourseTraversable()) {
                    this.wasNearGround = false;
                }
            } else {
                this.waypointX = this.targetedEntity.getX();
                this.waypointY = 10.0D;
                this.waypointZ = this.targetedEntity.getZ();
                if (getY() < 15.0D) {
                    this.wasNearGround = true;
                }
            }
        }
    }
}
