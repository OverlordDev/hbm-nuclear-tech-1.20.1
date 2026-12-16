package com.hbm.port.entity.glyphid;

import com.hbm.port.config.HbmConfig;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.hbm.port.HbmPort;
import com.hbm.port.block.glyphid.GlyphidHive;
import com.hbm.port.block.glyphid.GlyphidBaseBlock;
import com.hbm.port.block.deco.DecoRegistration;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidScout}, tier 0 of the hive.
 *
 * <p>Values: hitbox 1.25 x 0.75, scale 0.75, 20 health, speed 1.5, 5 attack damage,
 * {@code isArmorBroken = (amount)^2}, poison III for 200 ticks on every melee hit, no extended
 * targeting, a 10 block player search and the original light rule (light level at most 7, without
 * the vanilla random roll).</p>
 *
 * <p>The full hive sequence is ported: {@link #expandHive()} searches the original 45 block
 * radius around the home position for a solid spot, marks basalt as a large hive, creates the
 * radius-5 nest waypoint and hands the build hive task around. Every tenth tick at the
 * destination the timer advances: one creates the retreat waypoint at home (1200 ticks, radius 6)
 * and slowness X for 40 seconds, five builds {@code GlyphidHive.generateSmall} after the original
 * power-5 non-destructive explosion. A Big Man Johnson within eight blocks switches the scout to
 * the terraform task (60 block radius, 20 block minimum hive distance).
 *
 * <p>{@code canBuildHiveHere()} still finds the base block by registry name so the check works
 * for all three hive subtypes.</p>
 */
public class EntityGlyphidScout extends EntityGlyphid {
    boolean hasTarget;
    int timer;
    int scoutingRange = 45;
    int minDistanceToHive = 8;
    boolean useLargeHive;
    float largeHiveChance = HbmConfig.largeHiveChance();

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

        if (getCurrentTask() == TASK_BUILD_HIVE || getCurrentTask() == TASK_TERRAFORM) {
            if (!this.level().isClientSide && !this.hasTarget) {
                // A Big Man Johnson nearby switches the scout into its terraforming task.
                if (this.scoutingRange != 60 && hasNuclearGlyphidNearby()) {
                    setCurrentTask(TASK_TERRAFORM, null);
                }
                if (expandHive()) {
                    addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 180 * 20, 1));
                    this.hasTarget = true;
                }
            }
            // Fixes the edge case where glyphids have no task and yet hasTarget is true.
            if (this.taskWaypoint == null && this.hasTarget) this.hasTarget = false;

            if (getCurrentTask() == TASK_TERRAFORM && super.isAtDestination() && canBuildHiveHere()) {
                communicate(TASK_TERRAFORM, this.taskWaypoint);
            }

            if (this.tickCount % 10 == 0 && isAtDestination()) {
                tickHiveBuild();
            }
        }
    }

    /** The five-step hive timer: retreat waypoint, reinforcement calls, then the hive itself. */
    public void tickHiveBuild() {
        this.timer++;

        if (!this.level().isClientSide && canBuildHiveHere()) {
            if (this.timer == 1) {
                GlyphidWaypoint additional = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
                additional.moveTo(getX(), getY(), getZ(), 0F, 0F);
                additional.setWaypointType(TASK_IDLE);

                // First, go home and get reinforcements.
                GlyphidWaypoint home = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
                home.setWaypointType(TASK_RETREAT_FOR_REINFORCEMENTS);
                home.setAdditionalWaypoint(additional);
                home.moveTo(this.homeX, this.homeY, this.homeZ, 0F, 0F);
                home.maxAge = 1_200;
                home.radius = 6;
                this.level().addFreshEntity(home);

                this.taskWaypoint = home;
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 * 20, 10));
                communicate(TASK_RETREAT_FOR_REINFORCEMENTS, this.taskWaypoint);
            } else if (this.timer >= 5) {
                this.level().explode(this, getX(), getY(), getZ(), 5F,
                        Level.ExplosionInteraction.NONE);
                GlyphidHive.generateSmall(this.level(), (int) Math.floor(getX()),
                        (int) Math.floor(getY()), (int) Math.floor(getZ()), this.random,
                        getSubtype() != TYPE_NORMAL, false);
                discard();
            } else {
                communicate(TASK_FOLLOW, this.taskWaypoint);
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

    /** {@code hasNuclearGlyphidNearby}: a Big Man Johnson within eight blocks. */
    public boolean hasNuclearGlyphidNearby() {
        int radius = 8;
        AABB box = new AABB(getX() - radius, getY() - radius, getZ() - radius,
                getX() + radius, getY() + radius, getZ() + radius);
        return !this.level().getEntitiesOfClass(EntityGlyphidNuclear.class, box).isEmpty();
    }

    /**
     * {@code expandHive}: picks a nest around the home position, requires a solid block below it
     * and at least {@code minDistanceToHive} blocks of distance, then creates the build-hive
     * waypoint (radius 5, high priority for a basalt large hive) and hands the task around.
     * Basalt switches to the large hive and applies speed IV for a minute.
     */
    @Override
    public boolean expandHive() {
        int nestX = this.random.nextInt((this.homeX + this.scoutingRange) - (this.homeX - this.scoutingRange))
                + (this.homeX - this.scoutingRange);
        int nestZ = this.random.nextInt((this.homeZ + this.scoutingRange) - (this.homeZ - this.scoutingRange))
                + (this.homeZ - this.scoutingRange);
        int nestY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, nestX, nestZ);
        BlockPos below = new BlockPos(nestX, nestY - 1, nestZ);
        BlockState belowState = this.level().getBlockState(below);

        boolean distanceCheck = new Vec3(nestX - this.homeX, nestY - this.homeY,
                nestZ - this.homeZ).length() > this.minDistanceToHive;

        if (!distanceCheck || belowState.isAir() || !belowState.isRedstoneConductor(this.level(), below)
                || belowState.getBlock() instanceof GlyphidBaseBlock) {
            return false;
        }

        if (belowState.is(DecoRegistration.BASALT.get())) {
            this.useLargeHive = true;
            this.largeHiveChance /= 2;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 3));
        }

        if (!this.level().isClientSide) {
            GlyphidWaypoint nest = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
            nest.setWaypointType(getCurrentTask());
            nest.radius = 5;
            if (this.useLargeHive) nest.setHighPriority();
            nest.moveTo(nestX, nestY, nestZ, 0F, 0F);
            this.level().addFreshEntity(nest);

            this.taskWaypoint = nest;
            // Updates the task coordinates.
            setCurrentTask(getCurrentTask(), this.taskWaypoint);
            communicate(TASK_BUILD_HIVE, this.taskWaypoint);
        }

        return true;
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
