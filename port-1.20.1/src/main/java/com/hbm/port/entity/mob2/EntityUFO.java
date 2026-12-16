package com.hbm.port.entity.mob2;

import com.hbm.port.machine.turret.Turret2Impacts;
import com.hbm.port.radiation.IRadiationImmune;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BeamBulletEntity;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.RocketEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityUFO}.
 *
 * <p>Original values kept: 15 x 4 hitbox, 20000 health, fire immunity, 500 XP, 5 tick hurt
 * cooldown, never despawning, the 100 x 50 x 100 scan with secondaries, 35 block overshoot
 * waypoints above terrain, speed 5 against players and 2 otherwise, the 25 block beam trigger,
 * the 30 tick beam timer (1000 combine damage, 5 fire ticks and 5 RAD), the 300 tick attack
 * cycle (200 ticks of laser attacks every 2/4 ticks, 100 ticks of rockets every 10/20 ticks), the
 * death descent with the {@code entity.chopperDamage} cue at -10 and the 10 block explosion plus
 * {@code ExplosionNukeSmall} medium blast at 19 and a {@code coin_ufo} to every player within 200
 * blocks.</p>
 *
 * <p>Substitutions: the legacy NPC bullet configs are not ported, so {@code laserAttack} applies
 * one 35-60 laser hit and the {@code ufoBlast} sound, {@code rocketAttack} launches a ported
 * {@link BulletMK4Entity} with 50 damage and the original arc, the medium nuke is the ported
 * {@link Turret2Impacts#miniNuke}, and the {@code ufo} beam/explosion particle packets and boss
 * bar are omitted.</p>
 */
public class EntityUFO extends EntityUFOBase implements IRadiationImmune {
    private static final EntityDataAccessor<Byte> DATA_BEAM =
            SynchedEntityData.defineId(EntityUFO.class, EntityDataSerializers.BYTE);
    public int hurtCooldown;
    public int beamTimer;
    public int ufoDeathTick;
    private final List<Entity> secondaries = new ArrayList<>();

    public EntityUFO(EntityType<? extends EntityUFO> type, Level level) {
        super(type, level);
        this.xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20000.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_BEAM, (byte) 0);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    public void setBeam(boolean beam) {
        this.entityData.set(DATA_BEAM, (byte) (beam ? 1 : 0));
    }

    public boolean getBeam() {
        return this.entityData.get(DATA_BEAM) == 1;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 500000.0D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.hurtCooldown > 0) return false;
        boolean hit = super.hurt(source, amount);
        if (hit) this.hurtCooldown = 5;
        return hit;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 10.0F;
    }

    @Override
    protected boolean canAttackClass(Class<?> clazz) {
        return clazz != this.getClass() && clazz != BulletMK4Entity.class
                && clazz != BeamBulletEntity.class && clazz != RocketEntity.class;
    }

    @Override
    protected void updateEntityActionState() {
        if (!this.level().isClientSide()) {
            if (this.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
                this.discard();
                return;
            }
            if (this.hurtCooldown > 0) this.hurtCooldown--;
        }
        if (this.courseChangeCooldown > 0) this.courseChangeCooldown--;
        if (this.scanCooldown > 0) this.scanCooldown--;
        if (this.target != null && !this.target.isAlive()) this.target = null;

        if (this.scanCooldown <= 0) {
            List<Entity> entities = this.level().getEntities(this,
                    this.getBoundingBox().inflate(100.0D, 50.0D, 100.0D));
            this.secondaries.clear();
            this.target = null;
            for (Entity entity : entities) {
                if (!entity.isAlive() || !canAttackClass(entity.getClass())) continue;
                if (entity instanceof Player player) {
                    if (player.getAbilities().instabuild) continue;
                    if (player.hasEffect(MobEffects.INVISIBILITY)) continue;
                    if (this.target == null || this.distanceToSqr(entity) < this.distanceToSqr(this.target)) {
                        this.target = entity;
                    }
                }
                if (entity instanceof LivingEntity && this.distanceToSqr(entity) < 100.0D * 100.0D
                        && this.hasLineOfSight(entity) && entity != this.target) {
                    this.secondaries.add(entity);
                }
            }
            if (this.target == null && !this.secondaries.isEmpty()) {
                this.target = this.secondaries.get(this.random.nextInt(this.secondaries.size()));
            }
            this.scanCooldown = 50;
        }

        if (this.target != null && this.courseChangeCooldown <= 0) {
            Vec3 vec = new Vec3(this.getX() - this.target.getX(), 0.0D, this.getZ() - this.target.getZ());
            if (this.random.nextInt(3) > 0) {
                vec = vec.yRot((float) (Math.PI * 2.0D * this.random.nextDouble()));
            }
            double length = vec.length();
            if (length < 1.0E-4D) length = 1.0D;
            double overshoot = 35.0D;
            int wx = Mth.floor(this.target.getX() - vec.x / length * overshoot);
            int wz = Mth.floor(this.target.getZ() - vec.z / length * overshoot);
            int wy = (int) Math.max(heightAt(wx, wz) + 20 + this.random.nextInt(15),
                    Mth.floor(this.target.getY()) + 15);
            this.setWaypoint(wx, wy, wz);
            this.courseChangeCooldown = 40 + this.random.nextInt(20);
        }

        if (!this.level().isClientSide()) {
            if (this.beamTimer <= 0 && this.getBeam()) this.setBeam(false);
            if (this.target != null) {
                double dist = Math.abs(this.target.getX() - this.getX())
                        + Math.abs(this.target.getZ() - this.getZ());
                if (dist < 25.0D) this.beamTimer = 30;
            }
            if (this.beamTimer > 0) {
                this.beamTimer--;
                if (!this.getBeam()) {
                    HbmSounds.play(this.level(), getX(), getY(), getZ(), "entity.ufoBeam", 10.0F, 1.0F);
                    this.setBeam(true);
                }
                int ix = Mth.floor(this.getX());
                int iz = Mth.floor(this.getZ());
                int iy = 0;
                for (int i = Mth.ceil(this.getY()); i >= 0; i--) {
                    if (!this.level().getBlockState(new BlockPos(ix, i, iz)).isAir()) {
                        iy = i;
                        break;
                    }
                }
                if (iy < this.getY()) {
                    AABB area = new AABB(this.getX(), iy, this.getZ(), this.getX(), this.getY(), this.getZ())
                            .inflate(5.0D, 0.0D, 5.0D);
                    for (Entity e : this.level().getEntities(this, area)) {
                        if (!canAttackClass(e.getClass())) continue;
                        e.hurt(Mob2Hooks.source(this.level(), Mob2Hooks.COMBINE, this, e), 1000.0F);
                        e.setSecondsOnFire(5);
                        if (e instanceof LivingEntity living) {
                            RadiationContamination.contaminate(living,
                                    RadiationContamination.ContaminationType.CREATIVE, 5.0F);
                        }
                    }
                }
            }

            if (this.tickCount % 300 < 200) {
                if (this.tickCount % 4 == 0) {
                    if (!this.secondaries.isEmpty()) {
                        Entity e = this.secondaries.get(this.random.nextInt(this.secondaries.size()));
                        if (!e.isAlive()) this.secondaries.remove(e);
                        else laserAttack(e);
                    } else if (this.target != null) {
                        laserAttack(this.target);
                    }
                } else if (this.tickCount % 4 == 2) {
                    if (this.target != null) laserAttack(this.target);
                }
            } else {
                if (this.tickCount % 20 == 0) {
                    if (!this.secondaries.isEmpty()) {
                        Entity e = this.secondaries.get(this.random.nextInt(this.secondaries.size()));
                        if (!e.isAlive()) this.secondaries.remove(e);
                        else rocketAttack(e);
                    } else if (this.target != null) {
                        rocketAttack(this.target);
                    }
                } else if (this.tickCount % 20 == 10) {
                    if (this.target != null) rocketAttack(this.target);
                }
            }
        }

        this.setDeltaMovement(Vec3.ZERO);
        if (this.courseChangeCooldown > 0) {
            Vec3 delta = new Vec3(waypointX() - this.getX(), waypointY() - this.getY(), waypointZ() - this.getZ());
            double len = delta.length();
            double speed = this.target instanceof Player ? 5.0D : 2.0D;
            if (len > 5.0D) {
                if (isCourseTraversable(waypointX(), waypointY(), waypointZ(), len)) {
                    this.setDeltaMovement(delta.scale(speed / len));
                } else {
                    this.courseChangeCooldown = 0;
                }
            }
        }
    }

    /** One 35-60 laser roll on the target with the original geometry and sound. */
    public void laserAttack(Entity e) {
        if (this.level().isClientSide() || !(e instanceof LivingEntity living)) return;
        double dx = this.getX() - e.getX();
        double dz = this.getZ() - e.getZ();
        double angle = Math.toRadians(-80 + this.random.nextInt(160));
        double rx = dx * Math.cos(angle) - dz * Math.sin(angle);
        double rz = dx * Math.sin(angle) + dz * Math.cos(angle);
        // The pivot is the target-facing point 10 blocks off the saucer; the single bolt hits the target.
        double pivotX = this.getX() - rx * 10.0D;
        double pivotY = this.getY() + 0.5D;
        double pivotZ = this.getZ() - rz * 10.0D;
        Vec3 heading = new Vec3(e.getX() - pivotX, e.getY() + e.getBbHeight() / 2.0D - pivotY,
                e.getZ() - pivotZ);
        if (heading.lengthSqr() > 1.0E-6D) heading = heading.normalize();
        Mob2Hooks.attackIgnoreIFrame(living, Mob2Hooks.source(this.level(), Mob2Hooks.LASER, this, this),
                35.0F + this.random.nextInt(26));
        HbmSounds.play(this.level(), getX(), getY(), getZ(), "weapon.ballsLaser", 5.0F, 1.0F);
    }

    /** Ported rocket fallback: 50 damage projectile launched at the target's centre. */
    public void rocketAttack(Entity e) {
        if (this.level().isClientSide() || e == null) return;
        Vec3 heading = new Vec3(e.getX() - this.getX(),
                e.getY() + e.getBbHeight() / 2.0D - this.getY() - 0.5D, e.getZ() - this.getZ());
        if (heading.lengthSqr() > 1.0E-6D) heading = heading.normalize();
        BulletMK4Entity bullet = new BulletMK4Entity(this.level(), this, Mob2Bullets.UFO_ROCKET, 50.0F,
                0.02F, 0D, -0.5D, 0D);
        bullet.setPos(this.getX(), this.getY() - 0.5D, this.getZ());
        bullet.shoot(heading, 1.0F, 0.02F);
        this.level().addFreshEntity(bullet);
        Mob2Hooks.tryPlay(this.level(), "turret.richard_fire", getX(), getY(), getZ(), 5.0F, 1.0F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        this.ufoDeathTick = -30;
    }

    @Override
    protected void tickDeath() {
        this.ufoDeathTick++;
        if (this.getBeam()) this.setBeam(false);
        this.setDeltaMovement(this.getDeltaMovement().x, this.getDeltaMovement().y - 0.05D,
                this.getDeltaMovement().z);
        if (this.ufoDeathTick == -10) {
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "entity.chopperDamage", 10.0F, 1.0F);
        }
        if (this.ufoDeathTick == 19 && !this.level().isClientSide()) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 10.0F, true,
                    Level.ExplosionInteraction.MOB);
            Turret2Impacts.miniNuke(this.level(), this.getX(), this.getY(), this.getZ());
            var coinItem = Mob2Hooks.item("coin_ufo");
            ItemStack coin = coinItem == null ? ItemStack.EMPTY : new ItemStack(coinItem);
            for (Player player : this.level().getEntitiesOfClass(Player.class,
                    this.getBoundingBox().inflate(200.0D))) {
                if (!coin.isEmpty() && !player.getInventory().add(coin.copy())) {
                    player.drop(coin.copy(), false);
                }
            }
        }
        this.deathTime = Math.max(0, this.ufoDeathTick);
        if (this.ufoDeathTick >= 20 && !this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.discard();
        }
    }
}
