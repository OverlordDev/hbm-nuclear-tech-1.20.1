package com.hbm.port.entity.mob.botprime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.entity.mob.botprime.EntityBOTPrimeBody}, one worm segment.
 *
 * <p>Original values kept: part follow range 70, segment distance 3.5, max body speed 1.4,
 * nearest-player (128) target task with the same-worm selector, contact strength of three
 * quarters of the victim's health (100 otherwise), immunity to every potion effect, the orphan
 * death of {@code health - 1999} once the follow check ran without a live followed segment, the
 * 1-in-60 orphan explosion of strength 2.0, and the body laser every 10 attack ticks resetting
 * to -20 through non-solids.</p>
 *
 * <p>Substitutions: {@code EntityAINearestAttackableTargetNT} becomes the vanilla
 * nearest-attackable-player goal (the selector is moot for the player class);
 * {@code isPotionApplicable == false} becomes refusing every {@code addEffect}.</p>
 */
public class EntityBOTPrimeBody extends EntityBOTPrimeBase {
    public EntityBOTPrimeBody(EntityType<? extends EntityBOTPrimeBody> type, Level level) {
        super(type, level);
        this.rangeForParts = 70.0D;
        this.segmentDistance = 3.5D;
        this.maxBodySpeed = 1.4D;
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public float getAttackStrength(Entity target) {
        if (target instanceof LivingEntity living) {
            return living.getHealth() * 0.75F;
        }
        return 100F;
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, Entity source) {
        return false;
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        updateEntityActionState();
        updateMovement();
        if (this.didCheck) {
            if (this.targetedEntity == null || !this.targetedEntity.isAlive()) {
                setHealth(getHealth() - 1999.0F);
            }
            if ((this.followed == null || !this.followed.isAlive()) && this.random.nextInt(60) == 0) {
                this.level().explode(this, getX(), getY(), getZ(), 2.0F, false,
                        Level.ExplosionInteraction.TNT);
            }
        }
        if (this.followed != null && this.followed.isAlive() && getTarget() != null) {
            if (canEntityBeSeenThroughNonSolids(getTarget())) {
                this.attackCounter += 1;
                if (this.attackCounter == 10) {
                    laserAttack(getTarget(), false);
                    this.attackCounter = -20;
                }
            } else if (this.attackCounter > 0) {
                this.attackCounter -= 1;
            }
        } else if (this.attackCounter > 0) {
            this.attackCounter -= 1;
        }
        if (this.targetedEntity != null) {
            faceSegment(this.targetedEntity);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.targetedEntity != null) {
            faceSegment(this.targetedEntity);
        }
    }

    private void faceSegment(Entity target) {
        double dx = target.getX() - getX();
        double dy = target.getY() - getY();
        double dz = target.getZ() - getZ();
        float horizontal = (float) Math.sqrt(dx * dx + dz * dz);
        this.yRotO = getYRot();
        setYRot((float) (Math.atan2(dx, dz) * 180.0D / Math.PI));
        this.xRotO = getXRot();
        setXRot((float) (Math.atan2(dy, horizontal) * 180.0D / Math.PI));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("partID", getPartNumber());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPartNumber(tag.getInt("partID"));
    }
}
