package com.hbm.port.entity.mob2;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;

/**
 * Port of {@code com.hbm.entity.mob.EntityUndeadSoldier}.
 *
 * <p>Original values kept: 0.6 x 1.8 hitbox, follow range 40, 0.25 speed, 5 attack damage, undead
 * creature attribute, zombie/skeleton sound set selected by the synced type byte (0 zombie,
 * 1 skeleton, random on spawn), the taurun armor set and random gun (heavy revolver, light
 * revolver, carbine, maresleg, greasegun) on spawn, no drops or equipment drops, and the spawn
 * rule (not peaceful, no collision, no liquid).</p>
 */
public class EntityUndeadSoldier extends Monster {
    public static final int DW_TYPE = 12;
    public static final byte TYPE_ZOMBIE = 0;
    public static final byte TYPE_SKELETON = 1;
    private static final EntityDataAccessor<Byte> DATA_TYPE =
            SynchedEntityData.defineId(EntityUndeadSoldier.class, EntityDataSerializers.BYTE);

    public EntityUndeadSoldier(EntityType<? extends EntityUndeadSoldier> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D);
    }

    public static boolean checkSoldierSpawnRules(EntityType<EntityUndeadSoldier> type, ServerLevelAccessor level,
            MobSpawnType spawnType, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_TYPE, TYPE_ZOMBIE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("soldierType", this.entityData.get(DATA_TYPE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("soldierType")) this.entityData.set(DATA_TYPE, tag.getByte("soldierType"));
    }

    public byte getSoldierType() {
        return this.entityData.get(DATA_TYPE);
    }

    public void setSoldierType(byte type) {
        this.entityData.set(DATA_TYPE, type);
    }

    public static boolean checkSpawnHere(Level level, net.minecraft.world.entity.Entity entity) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.noCollision(entity, entity.getBoundingBox())
                && !level.containsAnyLiquid(entity.getBoundingBox());
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, MobSpawnType spawnType) {
        return level.getDifficulty() != Difficulty.PEACEFUL;
    }

    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return level.noCollision(this, this.getBoundingBox())
                && !level.containsAnyLiquid(this.getBoundingBox()) && super.checkSpawnObstruction(level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Villager.class, true));
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, MobSpawnType spawnType,
            net.minecraft.world.entity.SpawnGroupData data, CompoundTag tag) {
        this.addRandomArmor();
        this.entityData.set(DATA_TYPE, this.random.nextBoolean() ? TYPE_ZOMBIE : TYPE_SKELETON);
        return super.finalizeSpawn(level, difficulty, spawnType, data, tag);
    }

    /** {@code addRandomArmor}: taurun set and one of the five guns. */
    public void addRandomArmor() {
        equip("taurun_helmet", EquipmentSlot.HEAD);
        equip("taurun_plate", EquipmentSlot.CHEST);
        equip("taurun_legs", EquipmentSlot.LEGS);
        equip("taurun_boots", EquipmentSlot.FEET);
        String gun = switch (this.random.nextInt(5)) {
            case 0 -> "gun_heavy_revolver";
            case 1 -> "gun_light_revolver";
            case 2 -> "gun_carbine";
            case 3 -> "gun_maresleg";
            default -> "gun_greasegun";
        };
        equip(gun, EquipmentSlot.MAINHAND);
    }

    private void equip(String id, EquipmentSlot slot) {
        var item = Mob2Hooks.item(id);
        if (item != null) this.setItemSlot(slot, new ItemStack(item));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.getSoldierType() == TYPE_ZOMBIE ? SoundEvents.ZOMBIE_AMBIENT
                : SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.getSoldierType() == TYPE_ZOMBIE ? SoundEvents.ZOMBIE_HURT : SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.getSoldierType() == TYPE_ZOMBIE ? SoundEvents.ZOMBIE_DEATH : SoundEvents.SKELETON_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (this.getSoldierType() == TYPE_ZOMBIE) this.playSound(SoundEvents.ZOMBIE_STEP, 0.15F, 1.0F);
        if (this.getSoldierType() == TYPE_SKELETON) this.playSound(SoundEvents.SKELETON_STEP, 0.15F, 1.0F);
    }

    @Override
    public net.minecraft.world.entity.MobType getMobType() {
        return net.minecraft.world.entity.MobType.UNDEAD;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) { }

    @Override
    protected void dropEquipment() { }
}
