package com.hbm.port.entity.mob2;

import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.IRadiationImmune;
import com.hbm.port.radiation.RadiationDamageSource;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityRADBeast} (Meltdown Elemental).
 *
 * <p>Original values kept: 0.6 x 1.8 hitbox, 120 health (360 for the leader), 16 attack damage,
 * armor 8, fire immunity, 30 XP, never despawning, wet drowning, the 100 tick vertical offset
 * roll, the upward thrust toward a higher target, the target id sync while {@code attackTime < 10},
 * the 2 block melee (20 tick cooldown, 16 damage) and the 30 block radiation attack (100 chunk
 * RAD at the elemental and 16 radiation damage, 20 tick cooldown), cancelled fall damage, the
 * geiger/blaze-hit/step-iron sounds, and the loot: polonium nuggets equal to looting, then one to
 * three rolls choosing depleted uranium / MOX / plutonium rods (or two waste items of the same
 * type when wet). The leader carries a {@code coin_radiation} with a 100% drop chance.</p>
 */
public class EntityRADBeast extends Monster implements IRadiationImmune {
    private static final EntityDataAccessor<Integer> DATA_TARGET_ID =
            SynchedEntityData.defineId(EntityRADBeast.class, EntityDataSerializers.INT);
    private float heightOffset = 0.5F;
    private int heightOffsetUpdateTime;
    private int attackTime;

    public EntityRADBeast(EntityType<? extends EntityRADBeast> type, Level level) {
        super(type, level);
        this.xpReward = 30;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.ATTACK_DAMAGE, 16.0D)
                .add(Attributes.ARMOR, 8.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_TARGET_ID, 0);
    }

    public void resetAttackTimeForTest() { this.attackTime = 0; }

    public EntityRADBeast makeLeader() {
        this.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 1.0F);
        var coin = Mob2Hooks.item("coin_radiation");
        if (coin != null) this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(coin));
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(360.0D);
        this.heal((float) this.getMaxHealth());
        return this;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return HbmSounds.get("item.geiger" + (1 + this.random.nextInt(6)));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return HbmSounds.get("step.iron");
    }

    @Override
    public float getLightLevelDependentMagicValue() {
        return 1.0F;
    }

    public int getUnfortunateSoulId() {
        return this.entityData.get(DATA_TARGET_ID);
    }

    public Entity getUnfortunateSoul() {
        int id = getUnfortunateSoulId();
        return id == 0 ? null : this.level().getEntity(id);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            if (this.isInWater()) this.hurt(this.damageSources().drown(), 1.0F);
            if (--this.heightOffsetUpdateTime <= 0) {
                this.heightOffsetUpdateTime = 100;
                this.heightOffset = 0.5F + (float) this.random.nextGaussian() * 3.0F;
            }
            LivingEntity target = this.getTarget();
            if (target == null || !target.isAlive()) {
                target = findTarget();
                this.setTarget(target);
            }
            if (target != null && target.getY() + target.getEyeHeight()
                    > this.getY() + this.getEyeHeight() + this.heightOffset) {
                Vec3 motion = this.getDeltaMovement();
                this.setDeltaMovement(motion.x, motion.y + (0.3D - motion.y) * 0.3D, motion.z);
            }
            if (this.attackTime > 0) this.attackTime--;
            if (target != null) {
                if (this.attackTime < 10) {
                    if (this.entityData.get(DATA_TARGET_ID) != target.getId()) {
                        this.entityData.set(DATA_TARGET_ID, target.getId());
                    }
                } else if (getUnfortunateSoulId() != 0) {
                    this.entityData.set(DATA_TARGET_ID, 0);
                }
                attackTarget(target);
            } else if (getUnfortunateSoulId() != 0) {
                this.entityData.set(DATA_TARGET_ID, 0);
            }
        }
        if (!this.onGround() && this.getDeltaMovement().y < 0.0D) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, motion.y * 0.6D, motion.z);
        }
        if (this.level().isClientSide()) {
            boolean leader = this.getMaxHealth() > 150F;
            for (int i = 0; i < 6 && !leader; i++) {
                this.level().addParticle(net.minecraft.core.particles.ParticleTypes.MYCELIUM,
                        this.getX() + (this.random.nextDouble() - 0.5D) * this.getBbWidth() * 1.5D,
                        this.getY() + this.random.nextDouble() * this.getBbHeight(),
                        this.getZ() + (this.random.nextDouble() - 0.5D) * this.getBbWidth() * 1.5D,
                        0.0D, 0.0D, 0.0D);
            }
            if (!leader && this.random.nextInt(6) == 0) {
                this.level().addParticle(net.minecraft.core.particles.ParticleTypes.FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5D) * this.getBbWidth(),
                        this.getY() + this.random.nextDouble() * this.getBbHeight() * 0.75D,
                        this.getZ() + (this.random.nextDouble() - 0.5D) * this.getBbWidth(),
                        0.0D, 0.0D, 0.0D);
            } else if (leader) {
                this.level().addParticle(net.minecraft.core.particles.ParticleTypes.LAVA,
                        this.getX() + (this.random.nextDouble() - 0.5D) * this.getBbWidth(),
                        this.getY() + this.random.nextDouble() * this.getBbHeight() * 0.75D,
                        this.getZ() + (this.random.nextDouble() - 0.5D) * this.getBbWidth(),
                        0.0D, 0.0D, 0.0D);
            }
        }
        super.tick();
    }

    private LivingEntity findTarget() {
        Player nearest = null;
        double best = 16.0D * 16.0D;
        for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(16.0D))) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) continue;
            double d = this.distanceToSqr(player);
            if (d < best && this.hasLineOfSight(player)) {
                best = d;
                nearest = player;
            }
        }
        return nearest;
    }

    private void attackTarget(LivingEntity target) {
        if (this.level().isClientSide()) return;
        float dist = this.distanceTo(target);
        if (this.attackTime <= 0 && dist < 2.0F
                && target.getBoundingBox().maxY > this.getBoundingBox().minY
                && target.getBoundingBox().minY < this.getBoundingBox().maxY) {
            this.attackTime = 20;
            this.doHurtTarget(target);
        } else if (dist < 30.0F) {
            if (this.attackTime == 0 && this.getTarget() != null) {
                RadiationData.increment(this.level(), Mth.floor(this.getX()), Mth.floor(this.getY()),
                        Mth.floor(this.getZ()), 100.0F);
                target.hurt(RadiationDamageSource.of(this.level()), 16.0F);
                this.swing(InteractionHand.MAIN_HAND);
                this.playAmbientSound();
                this.attackTime = 20;
            }
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            this.setYRot((float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!recentlyHit || this.level().isClientSide()) return;
        if (looting > 0) drop("nugget_polonium", looting);
        int count = this.random.nextInt(3) + 1;
        for (int i = 0; i < count; i++) {
            int r = this.random.nextInt(3);
            boolean wet = this.isInWater();
            if (r == 0) drop(wet ? "waste_uranium" : "rod_zirnox_uranium_fuel_depleted", wet ? 2 : 1);
            else if (r == 1) drop(wet ? "waste_mox" : "rod_zirnox_mox_fuel_depleted", wet ? 2 : 1);
            else drop(wet ? "waste_plutonium" : "rod_zirnox_plutonium_fuel_depleted", wet ? 2 : 1);
        }
    }

    private void drop(String id, int count) {
        var item = Mob2Hooks.item(id);
        if (item != null) this.spawnAtLocation(new ItemStack(item, count));
    }
}

