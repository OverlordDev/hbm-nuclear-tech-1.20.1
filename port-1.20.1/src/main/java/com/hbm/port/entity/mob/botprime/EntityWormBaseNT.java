package com.hbm.port.entity.mob.botprime;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.botprime.EntityWormBaseNT}, the shared segment logic of
 * BOT Prime.
 *
 * <p>Every field and number is the original one: aggro/course cooldowns, waypoint doubles, the
 * 60 block default surface, the damage redirection chain (a body segment forwards damage to its
 * followed segment, which forwards to the head), the peaceful-mode removal, the Y &lt; -10 / Y &lt; 3
 * motion lifts, the every-5-tick contact attack scan over the box inflated by 0.5, the
 * knockback formula {@code knockbackDivider * (distSq + 0.1)}, the empty {@code addVelocity}
 * (the worm is never pushed), volume 5 sounds, the 128 block follow search, the every-60-tick
 * re-follow and the segment spacing movement of {@code updateMovement}.</p>
 *
 * <p>Substitutions: {@code getEntityByID} becomes the server level entity lookup;
 * {@code setBeenAttacked} becomes the {@code recentlyHit} counter the head regeneration reads;
 * {@code canAttackClass} was already unconditional in the original and stays so.</p>
 */
public abstract class EntityWormBaseNT extends EntityBurrowingNT {
    public int aggroCooldown = 0;
    public int courseChangeCooldown = 0;
    public double waypointX;
    public double waypointY;
    public double waypointZ;
    protected Entity targetedEntity = null;
    protected boolean canFly = false;
    protected int dmgCooldown = 0;
    protected boolean wasNearGround;
    protected BlockPos spawnPoint = BlockPos.ZERO;
    protected double attackRange;
    protected double maxSpeed;
    protected double fallSpeed;
    protected double rangeForParts;
    protected LivingEntity followed;
    protected int surfaceY;
    private int headID;
    private int partNum;
    protected boolean didCheck;
    protected double maxBodySpeed;
    protected double segmentDistance;
    protected double knockbackDivider;
    /** Ticks since the last successful hit, the head's {@code recentlyHit} regeneration gate. */
    protected int recentlyHit = 0;

    protected EntityWormBaseNT(EntityType<? extends EntityWormBaseNT> type, Level level) {
        super(type, level);
        this.surfaceY = 60;
    }

    public int getPartNumber() {
        return this.partNum;
    }

    public void setPartNumber(int num) {
        this.partNum = num;
    }

    public Entity getHead() {
        if (this.level() instanceof ServerLevel server) return server.getEntity(this.headID);
        return null;
    }

    public int getHeadID() {
        return this.headID;
    }

    public void setHeadID(int id) {
        this.headID = id;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)
                || (source.getEntity() instanceof EntityWormBaseNT worm && worm.getHeadID() == getHeadID())) {
            return false;
        }
        this.recentlyHit = 100;
        if (getIsHead()) {
            return super.hurt(source, amount);
        }
        Entity head = this.targetedEntity;
        if (head != null && head != this) {
            return head.hurt(source, amount);
        }
        return super.hurt(source, amount);
    }

    protected void updateEntityActionState() {
        if (!this.level().isClientSide && this.level().getDifficulty() == Difficulty.PEACEFUL) {
            discard();
            return;
        }
        if (this.targetedEntity != null && !this.targetedEntity.isAlive()) {
            this.targetedEntity = null;
        }
        Vec3 motion = getDeltaMovement();
        if (getY() < -10.0D) {
            setDeltaMovement(motion.x, 1.0D, motion.z);
        } else if (getY() < 3.0D) {
            setDeltaMovement(motion.x, 0.3D, motion.z);
        }
        if (this.recentlyHit > 0) this.recentlyHit--;
        if (this.tickCount % 5 == 0) {
            attackEntitiesInList(this.level().getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(0.5D)));
        }
    }

    protected void attackEntitiesInList(List<LivingEntity> targets) {
        for (LivingEntity target : targets) {
            if (target == this) continue;
            // Original canAttackClass is unconditional; the same-worm guard stays verbatim.
            if (target instanceof EntityWormBaseNT worm && worm.getHeadID() == getHeadID()) continue;
            attackEntityAsMob(target);
        }
    }

    public boolean attackEntityAsMob(Entity target) {
        boolean hit = target.hurt(damageSources().mobAttack(this), getAttackStrength(target));
        if (hit) {
            double tx = (getBoundingBox().minX + getBoundingBox().maxX) / 2.0D;
            double tz = (getBoundingBox().minZ + getBoundingBox().maxZ) / 2.0D;
            double ty = (getBoundingBox().minY + getBoundingBox().maxY) / 2.0D;
            double deltaX = target.getX() - tx;
            double deltaZ = target.getZ() - tz;
            double deltaY = target.getY() - ty;
            double knockback = this.knockbackDivider * (deltaX * deltaX + deltaZ * deltaZ + deltaY * deltaY + 0.1D);
            target.push(deltaX / knockback, deltaY / knockback, deltaZ / knockback);
        }
        return hit;
    }

    /** Head: 1000. Body: three quarters of the victim's health, 100 for anything else. */
    public abstract float getAttackStrength(Entity target);

    @Override
    public void push(double x, double y, double z) { }

    @Override
    public void knockback(double strength, double x, double z) { }

    protected boolean isCourseTraversable() {
        return this.canFly || insideOpaqueBlock();
    }

    @Override
    protected float getSoundVolume() {
        return 5.0F;
    }

    @Override
    public void die(DamageSource source) {
        playSound(getDeathSound(), getSoundVolume(), 1.0F);
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("wormID", getHeadID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHeadID(tag.getInt("wormID"));
    }

    protected void updateMovement() {
        double targetingRange = 128.0D;
        if (this.targetedEntity != null
                && this.targetedEntity.distanceToSqr(this) < targetingRange * targetingRange) {
            this.waypointX = this.targetedEntity.getX();
            this.waypointY = this.targetedEntity.getY();
            this.waypointZ = this.targetedEntity.getZ();
        }
        if ((this.tickCount % 60 == 0 || this.tickCount == 1)
                && (this.targetedEntity == null || this.followed == null)) {
            findEntityToFollow(this.level().getEntitiesOfClass(EntityWormBaseNT.class,
                    getBoundingBox().inflate(this.rangeForParts)));
        }
        double deltaX = this.waypointX - getX();
        double deltaY = this.waypointY - getY();
        double deltaZ = this.waypointZ - getZ();
        double deltaDist = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        if (this.targetedEntity != null) {
            // Original faceEntity is a no-op in EntityWormBaseNT; rotation is set by the body/head.
        }
        double speed = Math.max(0.0D, Math.min(deltaDist - this.segmentDistance, this.maxBodySpeed));
        if (deltaDist < this.segmentDistance * 0.895D) {
            setDeltaMovement(getDeltaMovement().scale(0.8D));
        } else if (deltaDist > 0) {
            setDeltaMovement(deltaX / deltaDist * speed, deltaY / deltaDist * speed, deltaZ / deltaDist * speed);
        }
    }

    protected void findEntityToFollow(List<EntityWormBaseNT> segments) {
        for (EntityWormBaseNT segment : segments) {
            if (segment.getHeadID() == getHeadID()) {
                if (segment.getIsHead()) {
                    if (getPartNumber() == 0) {
                        this.targetedEntity = segment;
                    }
                    this.followed = segment;
                } else if (segment.getPartNumber() == getPartNumber() - 1) {
                    this.targetedEntity = segment;
                }
            }
        }
        this.didCheck = true;
    }
}
