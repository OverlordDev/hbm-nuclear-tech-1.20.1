package com.hbm.port.entity.mob2;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityPigeon}.
 *
 * <p>Original values kept: 0.5 x 1.0 hitbox, walking/flying state and fat flag in synced bytes,
 * the take-off rule (target, burning or 1/600), the landing roll (1/200), conditional swimming
 * and wandering, bread eating (one bread consumed, fat set, random.eat sound), flying thrust
 * {@code gauss*0.05 + (above terrain by 10 ? 0 : 0.04) + (in water ? 0.2 : 0)} with a 0.1 bounce
 * off the ground, the random yaw nudges, the fat pigeon bone-meal sweep over 25 blocks downward
 * and 1/10 chance to become thin, the animation timer fields, the 2x max health hit that bursts
 * into ten feathers, feather and chicken/cooked-chicken drops (3 when fat and cooked when
 * burning), and no pressure plates or fall damage.</p>
 *
 * <p>Substitutions: the original {@code ItemFertilizer} item is not ported, so the fat sweep uses
 * vanilla bone-meal growth and the level 2005 particle event; the sweat particle packet is
 * client-only and omitted.</p>
 */
public class EntityPigeon extends PathfinderMob {
    private static final EntityDataAccessor<Byte> DATA_FLYING =
            SynchedEntityData.defineId(EntityPigeon.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FAT =
            SynchedEntityData.defineId(EntityPigeon.class, EntityDataSerializers.BYTE);
    public float fallTime;
    public float dest;
    public float prevDest;
    public float prevFallTime;
    public float offGroundTimer = 1.0F;

    public EntityPigeon(EntityType<? extends EntityPigeon> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    public static boolean checkPigeonSpawnRules(EntityType<EntityPigeon> type, ServerLevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType, net.minecraft.core.BlockPos pos,
            net.minecraft.util.RandomSource random) {
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FLYING, (byte) 0);
        this.entityData.define(DATA_FAT, (byte) 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("flying", this.entityData.get(DATA_FLYING));
        tag.putByte("fat", this.entityData.get(DATA_FAT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("flying")) this.entityData.set(DATA_FLYING, tag.getByte("flying"));
        if (tag.contains("fat")) this.entityData.set(DATA_FAT, tag.getByte("fat"));
    }

    public int getFlyingState() {
        return this.entityData.get(DATA_FLYING);
    }

    public void setFlyingState(int state) {
        this.entityData.set(DATA_FLYING, (byte) state);
    }

    public boolean isFat() {
        return this.entityData.get(DATA_FAT) == 1;
    }

    public void setFat(boolean fat) {
        this.entityData.set(DATA_FAT, (byte) (fat ? 1 : 0));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new StartFlyingGoal());
        this.goalSelector.addGoal(0, new StopFlyingGoal());
        this.goalSelector.addGoal(1, new SwimConditionalGoal());
        this.goalSelector.addGoal(2, new EatBreadGoal());
        this.goalSelector.addGoal(5, new WanderConditionalGoal());
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (amount >= this.getMaxHealth() * 2.0F && !this.level().isClientSide()) {
            this.discard();
            for (int i = 0; i < 10; i++) {
                Vec3 vec = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(),
                        this.random.nextGaussian());
                if (vec.lengthSqr() > 1.0E-6D) vec = vec.normalize();
                ItemEntity feather = new ItemEntity(this.level(), this.getX() + vec.x,
                        this.getY() + this.getBbHeight() / 2.0D + vec.y, this.getZ() + vec.z,
                        new ItemStack(Items.FEATHER));
                feather.setDeltaMovement(vec.x * 0.5D, vec.y * 0.5D, vec.z * 0.5D);
                this.level().addFreshEntity(feather);
            }
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(SoundEvents.CHICKEN_STEP, 0.15F, 1.0F);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.level().isClientSide()) return;
        int j = this.random.nextInt(3) + this.random.nextInt(1 + looting);
        for (int k = 0; k < j; k++) this.spawnAtLocation(new ItemStack(Items.FEATHER));
        if (this.isOnFire()) {
            this.spawnAtLocation(new ItemStack(Items.COOKED_CHICKEN, this.isFat() ? 3 : 1));
        } else {
            this.spawnAtLocation(new ItemStack(Items.CHICKEN, this.isFat() ? 3 : 1));
        }
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        pigeonAiTick();
    }

    /** The original {@code updateAITasks} body, exposed for tests. */
    public void pigeonAiTick() {
        if (this.level().isClientSide()) return;
        if (this.getFlyingState() == 1) {
            int height = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    net.minecraft.util.Mth.floor(this.getX()), net.minecraft.util.Mth.floor(this.getZ()));
            boolean ceil = this.getY() - height > 10.0D;
            double motionY = this.random.nextGaussian() * 0.05D + (ceil ? 0.0D : 0.04D)
                    + (this.isInWater() ? 0.2D : 0.0D);
            if (this.onGround()) motionY = Math.abs(motionY) + 0.1D;
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, motionY, motion.z);
            if (this.random.nextInt(20) == 0) {
                this.setYRot(this.getYRot() + (float) this.random.nextGaussian() * 30.0F);
            }
            if (this.isFat() && this.random.nextInt(50) == 0) {
                int x = net.minecraft.util.Mth.floor(this.getX());
                int y = net.minecraft.util.Mth.floor(this.getY()) - 1;
                int z = net.minecraft.util.Mth.floor(this.getZ());
                for (int i = 0; i < 25; i++) {
                    net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y - i, z);
                    if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), this.level(), pos)) {
                        this.level().levelEvent(2005, pos, 0);
                        break;
                    }
                }
                if (this.random.nextInt(10) == 0) this.setFat(false);
            }
        } else if (!this.onGround() && this.getDeltaMovement().y < 0.0D) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, motion.y * 0.8D, motion.z);
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.prevFallTime = this.fallTime;
        this.prevDest = this.dest;
        this.dest = (float) ((double) this.dest + (double) (this.onGround() ? -1 : 4) * 0.3D);
        if (this.dest < 0.0F) this.dest = 0.0F;
        if (this.dest > 1.0F) this.dest = 1.0F;
        if (!this.onGround() && this.offGroundTimer < 1.0F) this.offGroundTimer = 1.0F;
        this.offGroundTimer = (float) ((double) this.offGroundTimer * 0.9D);
        if (!this.onGround() && this.getDeltaMovement().y < 0.0D) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, motion.y * 0.6D, motion.z);
        }
        this.fallTime += this.offGroundTimer * 2.0F;
    }

    private final class StartFlyingGoal extends Goal {
        @Override
        public boolean canUse() {
            return getFlyingState() == 0 && (getTarget() != null || isOnFire() || random.nextInt(600) == 0);
        }

        @Override
        public void start() {
            setFlyingState(1);
        }
    }

    private final class StopFlyingGoal extends Goal {
        @Override
        public boolean canUse() {
            return getFlyingState() == 1 && random.nextInt(200) == 0;
        }

        @Override
        public void start() {
            setFlyingState(0);
        }
    }

    private final class SwimConditionalGoal extends Goal {
        @Override
        public boolean canUse() {
            return getFlyingState() == 0 && (isInWater() || isInLava());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (random.nextFloat() < 0.8F) getJumpControl().jump();
        }
    }

    private final class EatBreadGoal extends Goal {
        private ItemEntity item;

        EatBreadGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isFat() || getFlyingState() != 0) return false;
            List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class,
                    getBoundingBox().inflate(10.0D, 10.0D, 10.0D));
            for (ItemEntity candidate : items) {
                if (candidate.getItem().is(Items.BREAD)) {
                    this.item = candidate;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return this.item != null && !this.item.isRemoved() && canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (this.item == null) return;
            getLookControl().setLookAt(this.item, 30.0F, getMaxHeadXRot());
            if (distanceTo(this.item) > 1.0D) {
                getNavigation().moveTo(this.item, 0.4D);
            } else {
                if (random.nextInt(3) == 0) {
                    ItemStack stack = this.item.getItem();
                    if (stack.getCount() > 1) {
                        ItemStack rest = stack.copy();
                        rest.shrink(1);
                        this.item.discard();
                        ItemEntity newItem = new ItemEntity(level(), this.item.getX(), this.item.getY(),
                                this.item.getZ(), rest);
                        level().addFreshEntity(newItem);
                    } else {
                        this.item.discard();
                    }
                }
                setFat(true);
                playSound(SoundEvents.GENERIC_EAT, 0.5F + 0.5F * random.nextInt(2),
                        (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
            }
        }
    }

    private final class WanderConditionalGoal extends Goal {
        private double x;
        private double y;
        private double z;

        WanderConditionalGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getFlyingState() != 0 || tickCount >= 100 || random.nextInt(120) != 0) return false;
            Vec3 pos = DefaultRandomPos.getPos(EntityPigeon.this, 10, 7);
            if (pos == null) return false;
            this.x = pos.x;
            this.y = pos.y;
            this.z = pos.z;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && getFlyingState() == 0;
        }

        @Override
        public void start() {
            getNavigation().moveTo(this.x, this.y, this.z, 0.2D);
        }
    }
}
