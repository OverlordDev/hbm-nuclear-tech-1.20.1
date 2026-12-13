package com.hbm.port.entity.glyphid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.hbm.port.HbmPort;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidScout}, tier 0 of the hive.
 *
 * <p>Values: hitbox 1.25 x 0.75, scale 0.75, 20 health, speed 1.5, 5 attack damage,
 * {@code isArmorBroken = (amount)^2}, poison III for 200 ticks on every melee hit, no extended
 * targeting, a 10 block player search and the original light rule (light level at most 7, without
 * the vanilla random roll).</p>
 *
 * <p>The hive construction itself needs {@code GlyphidHive.generateSmall} and the
 * {@code glyphid_base} / {@code glyphid_spawner} blocks, which belong to the hive stage, so
 * {@link #expandHive()} returns false and a scout never starts the five-step build sequence; the
 * task state machine, the retreat handling and {@link #canBuildHiveHere()} are ported so the hive
 * stage only has to fill in the structure. {@code hasNuclearGlyphidNearby} always returns false
 * for the same reason (Big Man Johnson is not part of this stage).</p>
 */
public class EntityGlyphidScout extends EntityGlyphid {
    boolean hasTarget;
    int timer;
    int scoutingRange = 45;
    int minDistanceToHive = 8;
    boolean useLargeHive;
    float largeHiveChance = GlyphidConfig.LARGE_HIVE_CHANCE;

    public EntityGlyphidScout(EntityType<? extends EntityGlyphidScout> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getScout().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getScout().speed)
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getScout().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 0.75D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getScout();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount, 2), 100);
    }

    /** Extreme measures for anti-scout bullying: poison III for 10 seconds. */
    @Override
    public boolean doHurtTarget(Entity victim) {
        if (super.doHurtTarget(victim) && victim instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 10 * 20, 3));
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        // Keep the target up to date, otherwise the scout can stall on a player that is gone.
        if (getTarget() != null && this.tickCount % 60 == 0) setTarget(findPlayerToAttack());
        // The original condition is a tautology ((task != A || task != B) is always true), so the
        // build task is re-asserted whenever the scout has no waypoint.
        if (this.taskWaypoint == null) setCurrentTask(TASK_BUILD_HIVE, null);
        if ((getCurrentTask() == TASK_BUILD_HIVE || getCurrentTask() == TASK_TERRAFORM)
                && !this.level().isClientSide && !this.hasTarget) {
            if (expandHive()) {
                addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 180 * 20, 1));
                this.hasTarget = true;
            }
        }
    }

    /** Returns true if the position is far enough from other hives; resets the task otherwise. */
    public boolean canBuildHiveHere() {
        int length = this.useLargeHive ? 16 : 8;
        Block base = BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, "glyphid_base"));
        for (int i = 0; i < 8; i++) {
            float angle = (float) Math.toRadians(360D / 16 * i);
            Vec3 rot = new Vec3(0D, 0D, length).yRot(angle);
            Vec3 from = new Vec3(getX(), getY() + 1, getZ());
            Vec3 to = new Vec3(getX() + rot.x, getY() + 1, getZ() + rot.z);
            BlockHitResult hit = this.level().clip(new ClipContext(from, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.MISS) continue;
            if (this.level().getBlockState(hit.getBlockPos()).is(base)) {
                setCurrentTask(TASK_IDLE, null);
                this.hasTarget = false;
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isAtDestination() {
        return getCurrentTask() == TASK_BUILD_HIVE && super.isAtDestination();
    }

    /** {@code hasNuclearGlyphidNearby}; Big Man Johnson is not part of this stage. */
    public boolean hasNuclearGlyphidNearby() {
        return false;
    }

    /** {@code expandHive}: needs the hive world feature, which belongs to a later stage. */
    @Override
    public boolean expandHive() {
        return false;
    }

    @Override
    public void carryOutTask() {
        if (!this.level().isClientSide && this.taskWaypoint == null) {
            switch (getCurrentTask()) {
                case TASK_INITIATE_RETREAT -> {
                    removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20, 4));
                    GlyphidWaypoint additional = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
                    additional.moveTo(getX(), getY(), getZ(), 0F, 0F);
                    additional.setWaypointType(TASK_IDLE);
                    GlyphidWaypoint home = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
                    home.setWaypointType(TASK_BUILD_HIVE);
                    home.setAdditionalWaypoint(additional);
                    home.setHighPriority();
                    home.radius = 6;
                    home.moveTo(this.homeX, this.homeY, this.homeZ, 0F, 0F);
                    this.level().addFreshEntity(home);
                    communicate(TASK_FOLLOW, home);
                }
                case TASK_TERRAFORM -> {
                    this.scoutingRange = 60;
                    this.minDistanceToHive = 20;
                }
                default -> { }
            }
        }
        super.carryOutTask();
    }

    @Override
    public boolean useExtendedTargeting() {
        return false;
    }

    /** No extended targeting and a short reach keep scouts on hive duty instead of chasing. */
    @Override
    protected Player findPlayerToAttack() {
        if (hasEffect(MobEffects.BLINDNESS)) return null;
        return this.level().getNearestPlayer(getX(), getY(), getZ(), 10D,
                entity -> entity instanceof Player player && !player.isCreative() && !player.isSpectator());
    }

    /**
     * {@code isValidLightLevel}: the vanilla implementation minus the random roll, so a scout
     * may spawn at any block light value of 7 or less.
     */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType spawnType) {
        return super.checkSpawnRules(level, spawnType) && level.getMaxLocalRawBrightness(blockPosition()) <= 7;
    }

    /** Spawn predicate for {@code SpawnPlacements}, mirroring {@code isValidLightLevel}. */
    public static boolean checkScoutSpawnRules(EntityType<EntityGlyphidScout> type, ServerLevelAccessor level,
                                               MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getMaxLocalRawBrightness(pos) <= 7;
    }

    /**
     * {@code playerBaseDirFinder}: the direction from the bug's location to the target, scaled by
     * 10 and added to the current position, used to make scouts expand toward a player's base.
     */
    public static Vec3 playerBaseDirFinder(Vec3 currentLocation, Vec3 target) {
        Vec3 dirVec = currentLocation.subtract(target).normalize();
        return new Vec3(currentLocation.x + dirVec.x * 10, currentLocation.y + dirVec.y * 10,
                currentLocation.z + dirVec.z * 10);
    }
}
