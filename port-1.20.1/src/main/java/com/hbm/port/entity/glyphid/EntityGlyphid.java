package com.hbm.port.entity.glyphid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.armor.IResistanceProvider;
import com.hbm.port.entity.mob.EntityParasiteMaggot;
import com.hbm.port.entity.mob.MobRegistration;
import com.hbm.port.explosion.BlockAllocatorGlyphidDig;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.item.food.FoodRegistration;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.pollution.PollutionHandler;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphid}, the shared base of the glyphid hive.
 *
 * <p>The task state machine, home coordinates, armour plates, subtype, wall climbing, the
 * original damage-threshold/resistance numbers, the meat drop and the spawn rules are ported
 * one to one. {@code EntityMob.experienceValue = 5} becomes {@code xpReward = 5}; the original
 * hitbox {@code setSize(1.75F, 1F)} lives on the entity type builder in
 * {@code GlyphidRegistration}, as 1.20.1 takes entity dimensions from the type.</p>
 *
 * <p>Substitutions, all documented in {@code merge/glyphids/NOTES.md}: the glyphid contribution
 * to {@code DamageResistanceHandler} (threshold from the armour plate count, resistance
 * multiplier, the "threshold cancels the hit" rule) is applied directly in {@link #hurtSuperclass}
 * through the {@link IResistanceProvider} implementation, and the global handler skips provider
 * entities so it is not applied twice; the 1.7.10 partial pathfinder becomes
 * {@code PathNavigation.moveTo}; the {@code blindness} lantern-breaking loop is dropped because
 * no lantern block exists in the port; the giblet particle packet and the debug waypoint
 * particles need unported systems. Infected death maggots are ported in {@link #die}.</p>
 */
public class EntityGlyphid extends Monster implements IResistanceProvider {
    public static final int TASK_IDLE = 0;
    /** Walk to the waypoint, then hand out the FOLLOW task to nearby glyphids. */
    public static final int TASK_RETREAT_FOR_REINFORCEMENTS = 1;
    /** Scout only: construct a new hive once the waypoint is reached. */
    public static final int TASK_BUILD_HIVE = 2;
    /** Create a waypoint at the home position and immediately initiate the retreat. */
    public static final int TASK_INITIATE_RETREAT = 3;
    /** Walk to the waypoint and enter IDLE once it is reached. */
    public static final int TASK_FOLLOW = 4;
    /** Nuclear glyphid only: self destruct and tell nearby scouts to retreat. */
    public static final int TASK_TERRAFORM = 5;
    /** Any interrupted task that hit an obstacle turns into digging. */
    public static final int TASK_DIG = 6;

    public static final int TYPE_NORMAL = 0;
    public static final int TYPE_INFECTED = 1;
    public static final int TYPE_RADIOACTIVE = 2;

    private static final EntityDataAccessor<Boolean> DATA_WALL =
            SynchedEntityData.defineId(EntityGlyphid.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ARMOR =
            SynchedEntityData.defineId(EntityGlyphid.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SUBTYPE =
            SynchedEntityData.defineId(EntityGlyphid.class, EntityDataSerializers.INT);

    public boolean hasHome;
    public int homeX;
    public int homeY;
    public int homeZ;
    protected int currentTask;
    /** Used by digging so the glyphid remembers what it was doing. */
    protected int previousTask;
    protected GlyphidWaypoint previousWaypoint;
    public int taskX;
    public int taskY;
    public int taskZ;

    /** Digging reach: bigger glyphids have a longer reach. */
    public int blastSize = Math.min((int) (3 * getGlyphidScale()) / 2, 5);
    public int blastResToDig = Math.min((int) (50 * (getGlyphidScale() * 2)), 150);
    public boolean shouldDig;

    protected boolean hasWaypoint;
    protected GlyphidWaypoint taskWaypoint;

    public EntityGlyphid(EntityType<? extends EntityGlyphid> type, Level level) {
        super(type, level);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getGrunt().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getGrunt().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getGrunt().damage);
    }

    /**
     * The original {@code getScale()}, renamed because 1.20.1 gives
     * {@link LivingEntity#getScale()} a different meaning (rendering and hitbox scaling). The size
     * factor drives reach, drop count and the damage tables.
     */
    public double getGlyphidScale() {
        return 1.0D;
    }

    /** The stat line of this variant; {@code EntityGlyphid.getStats()} in the original. */
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getGrunt();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        getEntityData().define(DATA_WALL, false);
        getEntityData().define(DATA_ARMOR, 0b11111);
        getEntityData().define(DATA_SUBTYPE, TYPE_NORMAL);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(4, new WanderGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new HuntPlayerGoal(this));
    }

    /**
     * Continuous player acquisition. The 1.7.10 code re-scanned only every 100 ticks and only on
     * two thirds of the hive, which left fresh glyphids passive for seconds and let a stale target
     * linger after the player left. A 1.20.1 target goal runs with the rest of the AI and keeps the
     * original range, creative/spectator filter, blindness rule and high-priority waypoint
     * override. Navigation toward the player belongs to {@link MeleeAttackGoal}, not here.
     * The original only searched while it had no target, so once acquired the target is kept until
     * it dies instead of being re-resolved or cleared every 20 ticks.
     */
    private static final class HuntPlayerGoal extends TargetGoal {
        private final EntityGlyphid glyphid;
        private LivingEntity target;

        private HuntPlayerGoal(EntityGlyphid glyphid) {
            super(glyphid, false);
            this.glyphid = glyphid;
            this.setFlags(java.util.EnumSet.of(Goal.Flag.TARGET));
            this.unseenMemoryTicks = 0;
        }

        @Override
        public boolean canUse() {
            // The original only ran findPlayerToAttack while entityToAttack was null.
            if (!canHunt() || this.glyphid.getTarget() != null) return false;
            Player player = this.glyphid.findPlayerToAttack();
            if (player == null) return false;
            this.target = player;
            return true;
        }

        @Override
        public void start() {
            this.glyphid.setTarget(this.target);
            super.start();
        }

        @Override
        public boolean canContinueToUse() {
            return canHunt() && this.target != null && this.target.isAlive()
                    && this.glyphid.getTarget() == this.target;
        }

        @Override
        public void tick() {
            // Never re-resolve an acquired target here: findPlayerToAttack returns null as soon
            // as the player steps out of range and clearing the target stopped MeleeAttackGoal
            // mid-chase, which made the glyphid stutter and stop attacking. The original kept
            // entityToAttack until the target died.
            if (this.target != null && !this.target.isAlive()) this.glyphid.setTarget(null);
        }

        @Override
        public void stop() {
            this.target = null;
            super.stop();
        }

        private boolean canHunt() {
            return !this.glyphid.hasEffect(MobEffects.BLINDNESS)
                    && (this.glyphid.taskWaypoint == null || !this.glyphid.taskWaypoint.highPriority);
        }
    }

    /** {@code updateWanderPath}: only wander while the task is idle. */
    private static final class WanderGoal extends WaterAvoidingRandomStrollGoal {
        private final EntityGlyphid glyphid;

        WanderGoal(EntityGlyphid glyphid) {
            super(glyphid, 1.0D);
            this.glyphid = glyphid;
        }

        @Override
        public boolean canUse() {
            return this.glyphid.getCurrentTask() == TASK_IDLE && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.glyphid.getCurrentTask() == TASK_IDLE && super.canContinueToUse();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (!this.hasHome) {
            this.homeX = Mth.floor(getX());
            this.homeY = Mth.floor(getY());
            this.homeZ = Mth.floor(getZ());
            this.hasHome = true;
        }
        if (hasEffect(MobEffects.BLINDNESS)) onBlinded();

        if (getCurrentTask() == TASK_FOLLOW) {
            if (isAtDestination() && !this.hasWaypoint) setCurrentTask(TASK_IDLE, null);
        } else if (getCurrentTask() == TASK_DIG && this.tickCount % 20 == 0 && isAtDestination()) {
            swing(InteractionHand.MAIN_HAND);
            digExplosion(this.taskX, this.taskY + 2, this.taskZ, this.blastSize);
            setCurrentTask(this.previousTask, this.previousWaypoint);
        }

        setBesideClimbableBlock(this.horizontalCollision);
        if (this.tickCount % 100 == 0) swing(InteractionHand.MAIN_HAND);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (hasEffect(MobEffects.BLINDNESS)) return;
        // MeleeAttackGoal owns navigation to the target. Re-pathing here after goalSelector has
        // stopped for an attack made every glyphid visibly stutter in place.
        if (getTarget() != null) return;

        PathNavigation navigation = getNavigation();
        Path path = navigation.getPath();
        if (path != null && !path.isDone()) return;

        if (getCurrentTask() == TASK_IDLE || isAtDestination()) return;
        if (this.taskWaypoint != null) {
            this.taskX = Mth.floor(this.taskWaypoint.getX());
            this.taskY = Mth.floor(this.taskWaypoint.getY());
            this.taskZ = Mth.floor(this.taskWaypoint.getZ());
            if (this.taskWaypoint.highPriority) setTarget(null);
        }
        if (!this.hasWaypoint) return;

        // The original pathfinds a partial path toward the waypoint and digs through obstacles.
        if (canDig() && getGlyphidScale() >= 1 && getCurrentTask() != TASK_DIG) {
            BlockHitResult obstacle = findWaypointObstruction();
            if (obstacle != null) {
                digToWaypoint(obstacle);
                return;
            }
        }
        navigation.moveTo(this.taskX + 0.5D, this.taskY, this.taskZ + 0.5D, 1.0D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof EntityGlyphid) return false;
        return GlyphidStats.handleAttack(this, source, amount);
    }

    /**
     * Entry point for the vanilla implementation, needed because
     * {@link GlyphidStats#handleAttack} would otherwise recurse into {@link #hurt}.
     */
    public boolean hurtSuperclass(DamageSource source, float amount) {
        float[] dtdr = getCurrentDTDR(source, amount, 0F, 0F);
        if (!isAbsolute(source)) {
            float threshold = dtdr[0];
            float resistance = dtdr[1];
            if ((threshold > 0F && threshold >= amount) || resistance >= 1F) return false;
            amount = (amount - threshold) * (1F - resistance);
        }
        boolean hit = super.hurt(source, amount);
        if (hit) onDamageDealt(source, amount);
        return hit;
    }

    /** {@code getCurrentDTDR}: threshold and resistance for this hit, before armour piercing. */
    public float[] getCurrentDTDR(DamageSource damage, float amount, float pierceDT, float pierce) {
        if (isAbsolute(damage)) return new float[] {0F, 0F};
        GlyphidStats.StatBundle stats = getStats();
        float threshold = stats.thresholdMultForArmor * getGlyphidArmor() / 5F;

        // Nukes shred through glyphids.
        if (damage.getMsgId().equals("nuclearBlast")) return new float[] {threshold * 0.25F, 0F};
        // Lasers and electricity are powerful too, particles are almost unaffected.
        if (damage.getMsgId().equals("laser")) return new float[] {threshold * 0.5F, stats.resistanceMult * 0.5F};
        if (damage.getMsgId().equals("electric")) return new float[] {threshold * 0.25F, stats.resistanceMult * 0.25F};
        if (damage.getMsgId().equals("subatomic")) return new float[] {0F, stats.resistanceMult * 0.1F};
        // Fire ignores threshold and most of the resistance.
        if (damage.is(DamageTypeTags.IS_FIRE)) return new float[] {0F, stats.resistanceMult * 0.2F};
        // Explosions keep half the threshold and lose most of the resistance.
        if (damage.is(DamageTypeTags.IS_EXPLOSION)) {
            return new float[] {threshold * 0.5F, stats.resistanceMult * 0.35F};
        }
        return new float[] {threshold, stats.resistanceMult};
    }

    /** {@code onDamageDealt}. */
    public void onDamageDealt(DamageSource damage, float amount) {
        if (isArmorBroken(amount)) breakOffArmor();
    }

    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.6, 2), 100);
    }

    public void breakOffArmor() {
        int armor = getArmorBits();
        List<Integer> indices = new ArrayList<>(Arrays.asList(0, 1, 2, 3, 4));
        for (int i = indices.size() - 1; i > 0; i--) {
            Collections.swap(indices, i, this.random.nextInt(i + 1));
        }
        for (Integer index : indices) {
            int bit = 1 << index;
            if ((armor & bit) > 0) {
                armor &= ~bit;
                armor &= 0b11111;
                getEntityData().set(DATA_ARMOR, armor);
                this.playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.0F, 1.25F);
                break;
            }
        }
    }

    public int getGlyphidArmor() {
        int total = 0;
        int armor = getArmorBits();
        for (int index = 0; index < 5; index++) {
            total += (armor & (1 << index)) != 0 ? 1 : 0;
        }
        return total;
    }

    public int getArmorBits() {
        return getEntityData().get(DATA_ARMOR);
    }

    public void setArmorBits(int bits) {
        getEntityData().set(DATA_ARMOR, bits & 0b11111);
    }

    public int getSubtype() {
        return getEntityData().get(DATA_SUBTYPE);
    }

    public void setSubtype(int subtype) {
        getEntityData().set(DATA_SUBTYPE, subtype);
    }

    public boolean isBesideClimbableBlock() {
        return getEntityData().get(DATA_WALL);
    }

    public void setBesideClimbableBlock(boolean climbable) {
        getEntityData().set(DATA_WALL, climbable);
    }

    @Override
    public boolean onClimbable() {
        return isBesideClimbableBlock();
    }

    /** {@code setInWeb}: glyphids ignore cobwebs entirely. */
    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motionMultiplier) { }

    /** {@code swingDuration}. */
    public int swingDuration() {
        return 15;
    }

    /** {@code updateArmSwingProgress}: the swing lasts {@link #swingDuration()} ticks. */
    @Override
    protected void updateSwingTime() {
        int duration = swingDuration();
        if (this.swinging) {
            ++this.swingTime;
            if (this.swingTime >= duration) {
                this.swingTime = 0;
                this.swinging = false;
            }
        } else {
            this.swingTime = 0;
        }
        this.oAttackAnim = this.attackAnim;
        this.attackAnim = (float) this.swingTime / (float) duration;
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (this.swinging) return false;
        swing(InteractionHand.MAIN_HAND);
        if (getSubtype() == TYPE_INFECTED && victim instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2));
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        }
        return super.doHurtTarget(victim);
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }

    /** {@code findPlayerToAttack}: a blinded glyphid loses its target entirely. */
    protected Player findPlayerToAttack() {
        if (hasEffect(MobEffects.BLINDNESS)) return null;
        double range = useExtendedTargeting() ? 128D : 16D;
        return this.level().getNearestPlayer(getX(), getY(), getZ(), range,
                entity -> entity instanceof Player player && !player.isCreative() && !player.isSpectator());
    }

    public boolean useExtendedTargeting() {
        return HbmConfig.rampantExtendedTargeting()
                || PollutionHandler.getPollution(this.level(), Mth.floor(getX()), Mth.floor(getY()),
                        Mth.floor(getZ()), PollutionType.SOOT) >= HbmConfig.targetingThreshold();
    }

    /** {@code onBlinded}: drop the target and the path. */
    public void onBlinded() {
        setTarget(null);
        getNavigation().stop();
    }

    protected boolean canDig() {
        return HbmConfig.rampantDig();
    }

    /** {@code dropFewItems}: half of all glyphids carry their meat, grilled when burning. */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        Item drop = isOnFire() ? FoodRegistration.item("glyphid_meat_grilled") : FoodRegistration.item("glyphid_meat");
        int count = meatDropCount(looting);
        if (drop != null && count > 0 && this.random.nextInt(2) == 0) {
            spawnAtLocation(new ItemStack(drop, count));
        }
    }

    /** The original expression {@code ((int) getScale() * 2) + looting}. */
    public int meatDropCount(int looting) {
        return ((int) getGlyphidScale() * 2) + looting;
    }

    /** Original {@code doesInfectedSpawnMaggots} (the nuclear glyphid overrides it to false). */
    public boolean doesInfectedSpawnMaggots() {
        return true;
    }

    /**
     * Original {@code onDeath} maggot branch: an infected glyphid that may spawn maggots leaves
     * {@code 2 + rand(3)} parasite maggots at {@code y + 0.5} with the original alternating
     * quarter-block offsets and matching horizontal motion, plus the woodbreak sound. The
     * {@code AuxParticlePacketNT("giblets")} packet is not ported.
     */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide || !doesInfectedSpawnMaggots() || getSubtype() != TYPE_INFECTED) return;
        spawnParasiteMaggots(2 + this.random.nextInt(3));
        this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR,
                net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 0.95F + this.level().random.nextFloat() * 0.2F);
    }

    /** Spawns {@code count} parasite maggots with the original offset/motion formula. */
    public void spawnParasiteMaggots(int count) {
        for (int k = 0; k < count; ++k) {
            float f = ((float) (k % 2) - 0.5F) * 0.5F;
            float f1 = ((float) (k / 2) - 0.5F) * 0.5F;
            EntityParasiteMaggot maggot = new EntityParasiteMaggot(MobRegistration.PARASITE_MAGGOT.get(), this.level());
            maggot.moveTo(getX() + (double) f, getY() + 0.5D, getZ() + (double) f1,
                    this.random.nextFloat() * 360.0F, 0.0F);
            maggot.setDeltaMovement(f, maggot.getDeltaMovement().y, f1);
            maggot.hurtMarked = true;
            this.level().addFreshEntity(maggot);
        }
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType spawnType) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (!level.noCollision(this, getBoundingBox())) return false;
        if (level.containsAnyLiquid(getBoundingBox())) return false;
        return super.checkSpawnRules(level, spawnType);
    }

    /** Spawn predicate for {@code SpawnPlacements}: {@code getCanSpawnHere} minus the body checks. */
    public static <T extends EntityGlyphid> boolean checkGlyphidSpawnRules(EntityType<T> type, ServerLevelAccessor level,
                                                                          MobSpawnType spawnType, BlockPos pos,
                                                                          RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return getTarget() == null && getCurrentTask() == TASK_IDLE && this.tickCount > 100;
    }

    /// TASK SYSTEM ///

    public int getCurrentTask() {
        return this.currentTask;
    }

    public GlyphidWaypoint getWaypoint() {
        return this.taskWaypoint;
    }

    public void setCurrentTask(int task, GlyphidWaypoint waypoint) {
        this.currentTask = task;
        this.taskWaypoint = waypoint;
        this.hasWaypoint = waypoint != null;
        if (waypoint != null) {
            this.taskX = Mth.floor(waypoint.getX());
            this.taskY = Mth.floor(waypoint.getY());
            this.taskZ = Mth.floor(waypoint.getZ());
            if (waypoint.highPriority) {
                setTarget(null);
                getNavigation().stop();
            }
        }
        carryOutTask();
    }

    public void carryOutTask() {
        switch (getCurrentTask()) {
            case TASK_RETREAT_FOR_REINFORCEMENTS -> {
                if (this.taskWaypoint != null) {
                    communicate(TASK_FOLLOW, this.taskWaypoint);
                    setCurrentTask(TASK_FOLLOW, this.taskWaypoint);
                }
            }
            case TASK_INITIATE_RETREAT -> {
                if (!this.level().isClientSide && this.taskWaypoint == null) {
                    GlyphidWaypoint additional = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
                    additional.moveTo(getX(), getY(), getZ(), 0F, 0F);
                    GlyphidWaypoint home = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
                    home.setWaypointType(TASK_RETREAT_FOR_REINFORCEMENTS);
                    home.setAdditionalWaypoint(additional);
                    home.setHighPriority();
                    home.moveTo(this.homeX, this.homeY, this.homeZ, 0F, 0F);
                    this.level().addFreshEntity(home);
                    this.taskWaypoint = home;
                    communicate(TASK_FOLLOW, home);
                    setCurrentTask(TASK_FOLLOW, this.taskWaypoint);
                }
            }
            case TASK_DIG -> this.shouldDig = true;
            default -> { }
        }
    }

    /** Copies a task and waypoint to nearby glyphids; scouts are exempt. */
    public void communicate(int task, GlyphidWaypoint waypoint) {
        int radius = waypoint != null ? waypoint.radius : 4;
        AABB box = new AABB(getX(), getY(), getZ(), getX(), getY(), getZ()).inflate(radius);
        for (EntityGlyphid bug : this.level().getEntitiesOfClass(EntityGlyphid.class, box, bug -> bug != this)) {
            if (bug instanceof EntityGlyphidScout) continue;
            if (bug.getCurrentTask() != task) bug.setCurrentTask(task, waypoint);
        }
    }

    /** What each variant does when it is time to expand the hive; only scouts implement it. */
    public boolean expandHive() {
        return false;
    }

    public boolean isAtDestination() {
        int destinationRadius = this.taskWaypoint != null ? (int) Math.pow(this.taskWaypoint.radius, 2) : 25;
        return distanceToSqr(this.taskX, this.taskY, this.taskZ) <= destinationRadius;
    }

    /// DIGGING SYSTEM ///

    public BlockHitResult findWaypointObstruction() {
        Vec3 eye = new Vec3(getX(), getY() + getEyeHeight(), getZ());
        Vec3 target = new Vec3(this.taskX, this.taskY, this.taskZ);
        BlockHitResult obstruction = this.level().clip(new ClipContext(eye, target,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (obstruction.getType() != HitResult.Type.MISS) {
            BlockState state = this.level().getBlockState(obstruction.getBlockPos());
            if (state.getBlock().getExplosionResistance() <= this.blastResToDig) return obstruction;
        }
        return null;
    }

    public void digToWaypoint(BlockHitResult obstacle) {
        GlyphidWaypoint target = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), this.level());
        target.moveTo(obstacle.getBlockPos().getX(), obstacle.getBlockPos().getY(), obstacle.getBlockPos().getZ(), 0F, 0F);
        target.radius = 5;
        this.level().addFreshEntity(target);

        this.previousTask = getCurrentTask();
        this.previousWaypoint = getWaypoint();
        setCurrentTask(TASK_DIG, target);
        getNavigation().moveTo(this.taskX + 0.5D, this.taskY, this.taskZ + 0.5D, 1.0D);
        communicate(TASK_DIG, target);
    }

    /**
     * The original dig blast: {@code ExplosionVNT} at the task position with
     * {@code BlockAllocatorGlyphidDig(blastResToDig)} and
     * {@code BlockProcessorStandard().setNoDrop()}, no entity or player processors, no SFX.
     */
    protected void digExplosion(int x, int y, int z, int radius) {
        ExplosionVNT vnt = new ExplosionVNT(this.level(), x, y, z, radius, this);
        vnt.setBlockAllocator(new BlockAllocatorGlyphidDig(this.blastResToDig));
        vnt.setBlockProcessor(new BlockProcessorStandard().setNoDrop());
        vnt.setEntityProcessor(null);
        vnt.setPlayerProcessor(null);
        vnt.explode();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("armor", (byte) getArmorBits());
        tag.putByte("subtype", (byte) getSubtype());
        tag.putBoolean("hasHome", this.hasHome);
        tag.putInt("homeX", this.homeX);
        tag.putInt("homeY", this.homeY);
        tag.putInt("homeZ", this.homeZ);
        tag.putBoolean("hasWaypoint", this.hasWaypoint);
        tag.putInt("taskX", this.taskX);
        tag.putInt("taskY", this.taskY);
        tag.putInt("taskZ", this.taskZ);
        tag.putInt("task", this.currentTask);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setArmorBits(tag.getByte("armor"));
        setSubtype(tag.getByte("subtype"));
        this.hasHome = tag.getBoolean("hasHome");
        this.homeX = tag.getInt("homeX");
        this.homeY = tag.getInt("homeY");
        this.homeZ = tag.getInt("homeZ");
        this.hasWaypoint = tag.getBoolean("hasWaypoint");
        this.taskX = tag.getInt("taskX");
        this.taskY = tag.getInt("taskY");
        this.taskZ = tag.getInt("taskZ");
        this.currentTask = tag.getInt("task");
    }

    private static boolean isAbsolute(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }
}
