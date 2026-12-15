package com.hbm.port.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

/**
 * Port of {@code com.hbm.entity.mob.EntityParasiteMaggot}.
 *
 * <p>Original values kept: 0.3 x 0.7 hitbox (on the type), 8 health, 1.0 movement speed,
 * 2.0 attack damage, silent walking ({@code canTriggerWalking() == false}), the 16 block
 * vulnerable-player search ({@code findPlayerToAttack}), always-valid light levels
 * ({@code isValidLightLevel() == true}), the arthropod creature attribute and
 * {@code renderYawOffset = rotationYaw} every tick.</p>
 *
 * <p>Substitutions: step silence has no 1.20.1 hook (the vanilla step sound remains); the 16 block search
 * becomes the follow range attribute plus a nearest-player target goal; the spawn check drops
 * only the light test, keeping the difficulty, collision and liquid tests of
 * {@code getCanSpawnHere}. The infected glyphid death spawn that creates these maggots in the
 * original lives in the glyphid slice and is documented there as unported; this slice registers
 * the entity and its spawn egg only.</p>
 */
public class EntityParasiteMaggot extends Monster {
    public EntityParasiteMaggot(EntityType<? extends EntityParasiteMaggot> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 1.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }


    @Override
    public void tick() {
        super.tick();
        this.yBodyRot = getYRot();
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, net.minecraft.world.entity.MobSpawnType spawnType) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (!level.noCollision(this, getBoundingBox())) return false;
        if (level.containsAnyLiquid(getBoundingBox())) return false;
        return true;
    }
}
