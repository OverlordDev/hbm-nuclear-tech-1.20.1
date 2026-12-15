package com.hbm.port.entity.mob;

import com.hbm.port.radiation.IRadiationImmune;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns2Registration;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.entity.mob.EntityCyberCrab}, base of the three crabs.
 *
 * <p>Original values kept: 0.75 x 0.35 hitbox (on the type in {@code MobRegistration}), 4 health,
 * 0.75 movement speed, panic at 0.75, wander at 0.5, arrow attack {0.5 speed, 60 tick interval,
 * 15 range}, player and living targets excluding crabs and creepers, radiation immunity, tau
 * immunity, the water/wet/burning 10 damage per tick, the death explosion (0.1 here, 3 for the
 * taint crab) and the ranged bullet {damage 3, critical, tau, {@code weapon.sawShoot} at volume 1
 * pitch 2}.</p>
 *
 * <p>Substitutions: the legacy {@code EntityBullet} has no ported type, so the shot is the ported
 * {@code BulletMK4Entity} with damage 3 aimed by setting the crab's rotation first; tau damage has
 * no ported damage type, so the immunity checks the {@code tau} message id only;
 * {@code getMaxSafePointTries} has no 1.20.1 hook and is dropped. The water check uses
 * {@code isInWater || isInRain || isOnFire} for the 1.7.10 {@code isWet}.</p>
 */
public class EntityCyberCrab extends Monster implements RangedAttackMob, IRadiationImmune {
    /** Legacy bullet damage of {@code attackEntityWithRangedAttack}. */
    public static final float BULLET_DAMAGE = 3F;
    /** {@code EntityBullet(world, this, entity, 1.6F, 2)} inaccuracy. */
    public static final float BULLET_INACCURACY = 2F;

    public EntityCyberCrab(EntityType<? extends EntityCyberCrab> type, Level level) {
        super(type, level);
        this.getNavigation().setCanFloat(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.75D);
    }

    /** The taint crab has no panic task in the original constructor. */
    protected boolean panics() {
        return true;
    }

    /** {@code arrowAI()}: the subclass hook of the original. */
    protected Goal rangedGoal() {
        return new RangedAttackGoal(this, 0.5D, 60, 15.0F);
    }

    /** Death explosion radius of {@code onUpdate}: 0.1F here, 3F for the taint crab. */
    protected float deathExplosionRadius() {
        return 0.1F;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        if (panics()) this.goalSelector.addGoal(0, new PanicGoal(this, 0.75D));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.5D));
        this.goalSelector.addGoal(4, rangedGoal());
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<LivingEntity>(this, LivingEntity.class, 0, true, true,
                target -> !(target instanceof EntityCyberCrab || target instanceof Creeper)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getMsgId().equals("tau")) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (isInWater() || isInWaterOrRain() || isOnFire()) {
            hurt(damageSources().generic(), 10F);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            this.level().explode(this, getX(), getY(), getZ(), deathExplosionRadius(), false,
                    Level.ExplosionInteraction.TNT);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return HbmSounds.get("entity.cybercrab");
    }

    @Override
    public SoundEvent getDeathSound() {
        return HbmSounds.get("entity.cybercrab");
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        faceTarget(target);
        BulletMK4Entity bullet = new BulletMK4Entity(this.level(), this, Guns2Registration.G12,
                BULLET_DAMAGE, BULLET_INACCURACY, 0.0D, 0.0D, 0.0D);
        this.level().addFreshEntity(bullet);
        HbmSounds.play(this.level(), getX(), getY(), getZ(), "weapon.sawShoot", 1.0F, 2.0F);
    }

    /** Aims the crab at the target so the facing-based bullet flies at it. */
    protected void faceTarget(LivingEntity target) {
        double dx = target.getX() - getX();
        double dy = target.getY() + target.getEyeHeight() * 0.5D - (getY() + getEyeHeight());
        double dz = target.getZ() - getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        setYRot((float) (Math.atan2(dx, dz) * 180.0D / Math.PI));
        setXRot((float) (-Math.atan2(dy, horizontal) * 180.0D / Math.PI));
        this.yRotO = getYRot();
        this.xRotO = getXRot();
    }

    /** {@code getMaxSafePointTries}: kept as a value for tests; no path hook uses it. */
    public int maxSafePointTries() {
        return getTarget() == null ? 3 : 3 + (int) (getHealth() - 1.0F);
    }

    protected static float clampYawFix(float yaw) {
        return Mth.wrapDegrees(yaw);
    }
}
