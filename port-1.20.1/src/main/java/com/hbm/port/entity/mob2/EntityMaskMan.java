package com.hbm.port.entity.mob2;

import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.radiation.IRadiationImmune;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns5Registration;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityMaskMan}.
 *
 * <p>Original values kept: 2 x 5 hitbox, 1000 health, 0.25 speed, follow range 100, attack damage
 * 15, knockback resistance 1.0, fire immunity, 100 XP, never despawning, the egg one-in-ten
 * execution, fire/magic immunity and projectile/explosion halving, the above-50 damage soft cap
 * {@code 50 + (amount - 50) * 0.5}, the 2.5 explosion at {@code y + 4} when crossing below half
 * health, and the death drops (M65-Z mask with a fitted combo filter, {@code coin_maskman}, the
 * original {@code bottled_cloud} when that absent item exists, and a skeleton skull).</p>
 *
 * <p>Substitutions: the NPC bullet configs ({@code MASKMAN_ORB/BOLT/ROCKET/TRACER/METEOR}) have no
 * ported projectile; the minigun fires ported {@link BulletMK4Entity} 7.62 FMJ rounds (damage 5,
 * spread 0.075), the missile and splash branches fire ported bullets with the original counts and
 * delays, and the orb direct-damages every player in 50 blocks with the original 15-20 laser roll.
 * Achievements and the boss bar are not ported.</p>
 */
public class EntityMaskMan extends Monster implements IRadiationImmune {
    public static final int LASER_DAMAGE_MIN = 15;
    public static final int LASER_DAMAGE_MAX = 20;
    private float lastHealth = 1000F;

    public EntityMaskMan(EntityType<? extends EntityMaskMan> type, Level level) {
        super(type, level);
        this.xpReward = 100;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 100.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    /** Spawn rules for the boss placement path: peaceful difficulty only is rejected. */
    public static boolean checkMaskmanSpawnRules(EntityType<EntityMaskMan> type,
            net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.entity.MobSpawnType spawnType,
            net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    public int xpRewardValue() { return this.xpReward; }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.FloatGoal(this));
        this.goalSelector.addGoal(2, new CasualApproachGoal(this));
        this.goalSelector.addGoal(2, new MinigunGoal(this));
        this.goalSelector.addGoal(3, new LasergunGoal(this));
        this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof ThrownEgg && this.random.nextInt(10) == 0) {
            this.xpReward = 0;
            this.setHealth(0.0F);
            return true;
        }
        amount = modifyIncomingDamage(source, amount);
        return super.hurt(source, amount);
    }

    /** The exact damage modification chain of {@code EntityMaskMan.attackEntityFrom}. */
    public float modifyIncomingDamage(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE)) amount = 0F;
        if (source.is(DamageTypeTags.WITCH_RESISTANT_TO)) amount = 0F;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) amount *= 0.5F;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) amount *= 0.5F;
        if (amount > 50F) amount = 50F + (amount - 50F) * 0.5F;
        return amount;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.isAlive()) {
            float max = this.getMaxHealth();
            if (this.lastHealth >= max / 2F && this.getHealth() < max / 2F) {
                this.lastHealth = this.getHealth();
                this.level().explode(this, this.getX(), this.getY() + 4.0D, this.getZ(), 2.5F,
                        Level.ExplosionInteraction.MOB);
            }
        }
        this.lastHealth = this.getHealth();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.level().isClientSide) return;
        ItemStack mask = new ItemStack(Mob2Hooks.item("gas_mask_m65"));
        ItemStack filter = new ItemStack(Mob2Hooks.item("gas_mask_filter_combo"));
        if (!mask.isEmpty() && !filter.isEmpty()) GasMaskFilters.install(mask, filter);
        this.spawnAtLocation(mask);
        addIfPresent(this, "coin_maskman", 1);
        addIfPresent(this, "bottled_cloud", 1);
        this.spawnAtLocation(new ItemStack(Items.SKELETON_SKULL));
    }

    private static void addIfPresent(Entity entity, String id, int count) {
        var item = Mob2Hooks.item(id);
        if (item != null) entity.spawnAtLocation(new ItemStack(item, count));
    }

    /** {@code EntityAIMaskmanCasualApproach}: circles the target between 10 and 20 blocks. */
    static final class CasualApproachGoal extends Goal {
        private final EntityMaskMan owner;
        private int pathTimer;
        private double lastX;
        private double lastY;
        private double lastZ;

        CasualApproachGoal(EntityMaskMan owner) {
            this.owner = owner;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.owner.getTarget();
            if (target == null || !target.isAlive()) return false;
            if (--this.pathTimer <= 0) {
                double[] p = approachPos();
                this.pathTimer = 4 + this.owner.getRandom().nextInt(7);
                return this.owner.getNavigation().moveTo(p[0], p[1], p[2], 1.0D);
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = this.owner.getTarget();
            return target != null && target.isAlive() && !this.owner.getNavigation().isDone();
        }

        @Override
        public void start() {
            this.pathTimer = 0;
        }

        @Override
        public void stop() {
            this.owner.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = this.owner.getTarget();
            if (target == null) return;
            this.owner.getLookControl().setLookAt(target, 30F, 30F);
            double d0 = this.owner.distanceToSqr(target);
            this.pathTimer--;
            if ((this.lastX == 0.0D && this.lastY == 0.0D && this.lastZ == 0.0D
                    || target.distanceToSqr(this.lastX, this.lastY, this.lastZ) >= 1.0D
                    || this.owner.getRandom().nextFloat() < 0.05F)) {
                this.lastX = target.getX();
                this.lastY = target.getBoundingBox().minY;
                this.lastZ = target.getZ();
                this.pathTimer = 4 + this.owner.getRandom().nextInt(7);
                if (d0 > 1024.0D) this.pathTimer += 10;
                else if (d0 > 256.0D) this.pathTimer += 5;
                double[] p = approachPos();
                if (!this.owner.getNavigation().moveTo(p[0], p[1], p[2], 1.0D)) this.pathTimer += 15;
            }
        }

        private double[] approachPos() {
            LivingEntity target = this.owner.getTarget();
            Vec3 vec = new Vec3(this.owner.getX() - target.getX(), this.owner.getY() - target.getY(),
                    this.owner.getZ() - target.getZ());
            double range = Math.min(vec.length(), 20.0D) - 10.0D;
            vec = vec.normalize();
            double x = this.owner.getX() + vec.x * range + this.owner.getRandom().nextGaussian() * 2.0D;
            double y = this.owner.getY() + vec.y - 5.0D + this.owner.getRandom().nextInt(11);
            double z = this.owner.getZ() + vec.z * range + this.owner.getRandom().nextGaussian() * 2.0D;
            return new double[]{x, y, z};
        }
    }

    /** {@code EntityAIMaskmanMinigun}: 7.62mm bursts between 5 and 10 blocks, one round per 3 ticks. */
    static final class MinigunGoal extends Goal {
        private final EntityMaskMan owner;
        private final int delay = 3;
        private int timer = 3;

        MinigunGoal(EntityMaskMan owner) {
            this.owner = owner;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.owner.getTarget();
            if (target == null || !target.isAlive()) return false;
            double dist = this.owner.distanceTo(target);
            return dist > 5.0D && dist < 10.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() || !this.owner.getNavigation().isDone();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = this.owner.getTarget();
            if (target != null) this.owner.getLookControl().setLookAt(target, 15F, 15F);
            if (--this.timer <= 0) {
                this.timer = this.delay;
                if (target != null && !this.owner.level().isClientSide) {
                    BulletMK4Entity bullet = new BulletMK4Entity(this.owner.level(), this.owner,
                            Guns5Registration.R762_FMJ, 5F, 0.075F, -1.5D, -1.5D, 0D);
                    this.owner.level().addFreshEntity(bullet);
                    HbmSounds.play(this.owner.level(), this.owner.getX(), this.owner.getY(),
                            this.owner.getZ(), "weapon.calShoot", 1.0F, 1.0F);
                }
            }
        }
    }

    /** {@code EntityAIMaskmanLasergun}: orbs/missiles/splash when the target is farther than 10. */
    static final class LasergunGoal extends Goal {
        private static final int[][] ATTACKS = {{60, 5}, {10, 10}, {40, 3}};
        private final EntityMaskMan owner;
        private int attack;
        private int timer;
        private int attackCount;

        LasergunGoal(EntityMaskMan owner) {
            this.owner = owner;
            this.attack = owner.getRandom().nextInt(3);
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.owner.getTarget();
            return target != null && this.owner.distanceTo(target) > 10.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() || !this.owner.getNavigation().isDone();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = this.owner.getTarget();
            if (--this.timer <= 0) {
                this.timer = ATTACKS[this.attack][0];
                if (target != null && !this.owner.level().isClientSide) {
                    switch (this.attack) {
                        case 0 -> this.owner.fireOrb(target);
                        case 1 -> this.owner.fireMissile(target);
                        default -> this.owner.fireSplash(target);
                    }
                }
                this.attackCount++;
                if (this.attackCount >= ATTACKS[this.attack][1]) {
                    this.attackCount = 0;
                    this.attack = (this.attack + this.owner.getRandom().nextInt(2)) % 3;
                }
            }
            this.owner.setYRot(this.owner.getYHeadRot());
        }
    }

    /** ORB: teslaShoot sound and 15-20 laser damage to every player in 50 blocks. */
    public void fireOrb(LivingEntity target) {
        Level level = this.level();
        if (level.isClientSide) return;
        HbmSounds.play(level, getX(), getY(), getZ(), "weapon.teslaShoot", 1.0F, 1.0F);
        DamageSource source = Mob2Hooks.source(level, Mob2Hooks.LASER, this, this);
        double cx = target != null ? target.getX() : getX();
        double cy = target != null ? target.getY() : getY();
        double cz = target != null ? target.getZ() : getZ();
        for (Player player : level.getEntitiesOfClass(Player.class,
                new net.minecraft.world.phys.AABB(cx - 50, cy - 50, cz - 50, cx + 50, cy + 50, cz + 50))) {
            Mob2Hooks.attackIgnoreIFrame(player, source,
                    LASER_DAMAGE_MIN + this.random.nextInt(LASER_DAMAGE_MAX - LASER_DAMAGE_MIN + 1));
        }
    }

    /** MISSILE: ported bullet with the original arc and 15-20 damage. */
    public void fireMissile(LivingEntity target) {
        Level level = this.level();
        if (level.isClientSide) return;
        Vec3 delta = target.position().subtract(this.position());
        BulletMK4Entity bullet = new BulletMK4Entity(level, this, Mob2Bullets.UFO_ROCKET,
                LASER_DAMAGE_MIN + this.random.nextInt(6), 0F, 0D, 0D, 0D);
        bullet.setPos(getX(), getY() + getEyeHeight() - 0.3D, getZ());
        bullet.shoot(new Vec3(delta.x, 0, delta.z).normalize().add(0, 0.8D, 0), 1.0F, 0F);
        bullet.setDeltaMovement(delta.x * 0.05D, 0.5D + this.random.nextDouble() * 0.5D, delta.z * 0.05D);
        level.addFreshEntity(bullet);
        HbmSounds.play(level, getX(), getY(), getZ(), "weapon.hkShoot", 1.0F, 1.0F);
    }

    /** SPLASH: five tracers, each a ported 7.62 FMJ round aimed at the target. */
    public void fireSplash(LivingEntity target) {
        Level level = this.level();
        if (level.isClientSide) return;
        for (int i = 0; i < 5; i++) {
            BulletMK4Entity tracer = new BulletMK4Entity(level, this, Guns5Registration.R762_FMJ,
                    LASER_DAMAGE_MIN + this.random.nextInt(6), 0.05F, 0D, 0D, 0D);
            level.addFreshEntity(tracer);
        }
    }
}
