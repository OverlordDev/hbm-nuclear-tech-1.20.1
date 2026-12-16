package com.hbm.port.entity.mob2;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityPlasticBag} ("copy-pasted shit from the squid class").
 *
 * <p>Original values kept: 0.45 x 0.45 hitbox, the squid-style rotation and drift vectors with the
 * 100 tick idle cut-off and 1/50 random vector refresh, {@code gauss} drift motion while in water
 * with the upward lift when rotation passes 0.75*pi, sinking at 0.08 gravity with 0.98 damping out
 * of water, the 60 tick death on any hit dropping a plastic bag, sink threshold Y 45-63 with a
 * 1/10 roll, and ocean water-creature spawns (1-3, weight 1).</p>
 *
 * <p>Substitutions: the original buoyant item entity is not ported, so drops use a regular item
 * entity with a 10 tick pickup delay; the {@code plastic_bag} item (audit B#8 family, an inventory
 * container item with its own GUI) is not registered by the port, so the drop is skipped while
 * absent.</p>
 */
public class EntityPlasticBag extends WaterAnimal {
    private static final EntityDataAccessor<Integer> DATA_AGE =
            SynchedEntityData.defineId(EntityPlasticBag.class, EntityDataSerializers.INT);
    public float rotation;
    public float prevRotation;
    private float randomMotionSpeed;
    private float rotationVelocity;
    private float randomMotionVecX;
    private float randomMotionVecY;
    private float randomMotionVecZ;

    public EntityPlasticBag(EntityType<? extends EntityPlasticBag> type, Level level) {
        super(type, level);
        this.rotationVelocity = 1.0F / (this.random.nextFloat() + 1.0F) * 0.2F;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    public static boolean checkPlasticBagSpawnRules(EntityType<EntityPlasticBag> type,
            ServerLevelAccessor level, net.minecraft.world.entity.MobSpawnType spawnType,
            net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                && pos.getY() > 45 && pos.getY() < 63 && random.nextInt(10) == 0;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_AGE, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", this.entityData.get(DATA_AGE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Age")) this.entityData.set(DATA_AGE, tag.getInt("Age"));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide()) {
            this.discard();
            var item = Mob2Hooks.item("plastic_bag");
            if (item != null) {
                ItemStack stack = new ItemStack(item);
                net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(
                        this.level(), this.getX(), this.getY(), this.getZ(), stack);
                drop.setPickUpDelay(10);
                this.level().addFreshEntity(drop);
            }
        }
        return true;
    }

    @Override
    public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(ItemStack stack, float offset) {
        if (stack.isEmpty()) return null;
        net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(
                this.level(), this.getX(), this.getY() + offset, this.getZ(), stack);
        drop.setPickUpDelay(10);
        this.level().addFreshEntity(drop);
        return drop;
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
    public boolean isInWater() {
        AABB box = this.getBoundingBox().expandTowards(0.0D, -0.6D, 0.0D);
        return this.level().getBlockStates(box).anyMatch(state -> state.getFluidState().is(FluidTags.WATER));
    }

    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public void tick() {
        super.tick();
        this.prevRotation = this.rotation;
        this.rotation += this.rotationVelocity;
        if (this.rotation > (float) Math.PI * 2F) {
            this.rotation -= (float) Math.PI * 2F;
            if (this.random.nextInt(10) == 0) {
                this.rotationVelocity = 1.0F / (this.random.nextFloat() + 1.0F) * 0.2F;
            }
        }
        if (this.isInWater()) {
            float f;
            if (this.rotation < (float) Math.PI) {
                f = this.rotation / (float) Math.PI;
                if ((double) f > 0.75D) this.randomMotionSpeed = 0.1F;
            } else {
                this.randomMotionSpeed *= 0.999F;
            }
            if (!this.level().isClientSide()) {
                this.setDeltaMovement(this.randomMotionVecX * this.randomMotionSpeed,
                        this.randomMotionVecY * this.randomMotionSpeed,
                        this.randomMotionVecZ * this.randomMotionSpeed);
            }
            Vec3 motion = this.getDeltaMovement();
            f = Mth.sqrt((float) (motion.x * motion.x + motion.z * motion.z));
            this.yBodyRot += (-((float) Math.atan2(motion.x, motion.z)) * 180.0F / (float) Math.PI
                    - this.yBodyRot) * 0.1F;
            this.setYRot(this.yBodyRot);
            this.setXRot((float) (Math.atan2(motion.y, (double) f) * 180.0D / Math.PI));
        } else if (!this.level().isClientSide()) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(0.0D, (motion.y - 0.08D) * 0.98D, 0.0D);
        }
        updateActionState();
    }

    /** {@code EntityPlasticBag.updateEntityActionState}. */
    public void updateActionState() {
        if (this.level().isClientSide()) return;
        int age = this.entityData.get(DATA_AGE) + 1;
        this.entityData.set(DATA_AGE, age);
        if (age > 100) {
            this.randomMotionVecX = this.randomMotionVecY = this.randomMotionVecZ = 0.0F;
        } else if (this.random.nextInt(50) == 0 || !this.isInWater()
                || (this.randomMotionVecX == 0.0F && this.randomMotionVecY == 0.0F && this.randomMotionVecZ == 0.0F)) {
            float f = this.random.nextFloat() * (float) Math.PI * 2.0F;
            this.randomMotionVecX = Mth.cos(f) * 0.2F;
            this.randomMotionVecY = -0.1F + this.random.nextFloat() * 0.2F;
            this.randomMotionVecZ = Mth.sin(f) * 0.2F;
        }
    }

    @Override
    public void travel(Vec3 input) {
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType) {
        return this.getY() > 45.0D && this.getY() < 63.0D && this.random.nextInt(10) == 0 && super.checkSpawnRules(level, spawnType);
    }
}
