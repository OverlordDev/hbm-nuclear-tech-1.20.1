package com.hbm.port.entity.mob;

import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.parts.PartsRegistration;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns5Registration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityTaintCrab}.
 *
 * <p>Original values kept: 1.25 x 1.25 hitbox (on the type), 25 health, 0.5 movement speed, no
 * panic task, arrow attack {0.5, 5 tick interval, 5 minimum / 50 maximum range}, the
 * {@code zap(..., posY + 1.25, ..., 10, this)} call every tick, the radiation effect
 * ({@code HbmPotion.radiation}, 10 ticks, amplifier 15) on every non-crab living entity in the
 * +/-5 box, the always {@code coil_copper} drop plus the rare {@code coil_magnetized_tungsten},
 * the 3.0 death explosion and the flame-mode ranged shot at {@code sawShoot} pitch 0.5.</p>
 *
 * <p>Substitutions: the radiation potion is the ported {@code RadiationRegistration} effect; the
 * Sedna 7.62 FMJ bullet is the ported {@code BulletMK4Entity} with the {@code R762_FMJ} config
 * and damage 10 aimed by setting the crab's rotation first (the original velocity arguments of
 * the MK4 constructor are not recoverable from the call site); the flame particle packet and the
 * client beam positions have no synced equivalent, so {@link #zapTargets()} mirrors the server
 * zap list only.</p>
 */
public class EntityTaintCrab extends EntityCyberCrab {
    /** {@code PotionEffect(HbmPotion.radiation.id, 10, 15)}. */
    public static final int RADIATION_DURATION = 10;
    public static final int RADIATION_AMPLIFIER = 15;
    /** 7.62 FMJ bullet damage used for the ranged shot. */
    public static final float BULLET_DAMAGE = 10F;

    /** Beam endpoints of the last zap, world positions like the original {@code targets}. */
    public List<Vec3> zapTargets = new ArrayList<>();

    public EntityTaintCrab(EntityType<? extends EntityTaintCrab> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCyberCrab.createAttributes()
                .add(Attributes.MAX_HEALTH, 25.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D);
    }

    @Override
    protected boolean panics() {
        return false;
    }

    @Override
    protected Goal rangedGoal() {
        return new RangedAttackGoal(this, 0.5D, 5, 5, 50.0F);
    }

    @Override
    protected float deathExplosionRadius() {
        return 3.0F;
    }

    public List<Vec3> zapTargets() {
        return zapTargets;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel server) {
            zapTargets = MobZap.zap(server, position().add(0, 1.25, 0), 10.0D, this);
            AABB box = getBoundingBox().inflate(5.0D);
            for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (!(living instanceof EntityCyberCrab)) {
                    living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(),
                            RADIATION_DURATION, RADIATION_AMPLIFIER));
                }
            }
        }
        super.tick();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(PartsRegistration.item("coil_copper")));
        if (this.random.nextInt(200) - looting == 0) {
            spawnAtLocation(new ItemStack(MissingItemsRegistration.item("coil_magnetized_tungsten")));
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        faceTarget(target);
        BulletMK4Entity bullet = new BulletMK4Entity(this.level(), this, Guns5Registration.R762_FMJ,
                BULLET_DAMAGE, 0.0F, 0.0D, 0.0D, 0.0D);
        this.level().addFreshEntity(bullet);
        HbmSounds.play(this.level(), getX(), getY(), getZ(), "weapon.sawShoot", 1.0F, 0.5F);
    }
}
