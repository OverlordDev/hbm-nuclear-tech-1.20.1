package com.hbm.port.entity.mob.botprime;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.botprime.EntityBOTPrimeBase}.
 *
 * <p>Original values kept: 2.0 x 2.0 hitbox (on the type; the head type is 3.0 x 3.0),
 * immune to fire, airborne with no clipping, 15000 health, knockback resistance 1.0, air drag
 * 0.995, ground drag 0.98, knockback divider 1.0, never despawning, hurt sound
 * {@code mob.blaze.hit} and death sound {@code hbm:entity.bombDet}. The same-head selector used
 * by the body target goal is kept as {@link #sameWorm}.</p>
 *
 * <p>Substitutions: the MK3 {@code EntityBulletBaseNT} laser and bolt configs
 * ({@code WORM_LASER}: five bolts, damage 35-60, speed 1.0; {@code WORM_BOLT}: one bolt, damage
 * 15-25, speed 0.5, both {@code s_laser} damage) have no ported projectile type, so
 * {@link #laserAttack} applies the same damage rolls as hitscan electricity hits (the ported
 * {@code hbm:electricity} type stands in for {@code s_laser}) when the target can be seen
 * through non-solids, with the original {@code weapon.ballsLaser} sounds. The boss bar
 * ({@code BossStatus} in the original renderer) is not ported.</p>
 */
public abstract class EntityBOTPrimeBase extends EntityWormBaseNT {
    private static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "electricity"));
    /** {@code GunNPCFactory.getWormHeadBolt}: dmgMin 35, dmgMax 60, five bolts. */
    public static final int HEAD_BOLT_MIN = 35;
    public static final int HEAD_BOLT_MAX = 60;
    /** {@code GunNPCFactory.getWormBolt}: dmgMin 15, dmgMax 25, one bolt. */
    public static final int BOLT_MIN = 15;
    public static final int BOLT_MAX = 25;

    public int attackCounter = 0;

    protected EntityBOTPrimeBase(EntityType<? extends EntityBOTPrimeBase> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.dragInAir = 0.995F;
        this.dragInGround = 0.98F;
        this.knockbackDivider = 1.0D;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 15000.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    /** The original {@code selector}: false for fellow segments of the same worm. */
    protected boolean sameWorm(EntityWormBaseNT other) {
        return other.getHeadID() == getHeadID();
    }

    /** Line of sight through non-solids (fluids ignored), like {@code func_147447_a(..., false, true, false)}. */
    public boolean canEntityBeSeenThroughNonSolids(Entity target) {
        Vec3 from = position().add(0, getEyeHeight(), 0);
        Vec3 to = target.position().add(0, target.getEyeHeight(), 0);
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    public SoundEvent getDeathSound() {
        return HbmSounds.get("entity.bombDet");
    }

    /** Electricity damage source with the port coil's bypass tags. */
    protected DamageSource laserDamage() {
        Holder<DamageType> holder = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ELECTRICITY);
        return new DamageSource(holder, this, this);
    }

    protected void boltHit(LivingEntity target, int min, int max) {
        DamageSource source = laserDamage();
        float amount = min + this.random.nextInt(max - min + 1);
        if (!target.hurt(source, amount) && target.invulnerableTime > target.invulnerableDuration / 2) {
            target.invulnerableTime = 0;
            target.hurt(source, amount);
        }
    }

    public void laserAttack(Entity target, boolean head) {
        if (!(target instanceof LivingEntity living)) return;
        if (this.level().isClientSide) return;
        if (head) {
            for (int i = 0; i < 5; i++) {
                boltHit(living, HEAD_BOLT_MIN, HEAD_BOLT_MAX);
            }
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "weapon.ballsLaser", 5.0F, 0.75F);
        } else {
            boltHit(living, BOLT_MIN, BOLT_MAX);
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "weapon.ballsLaser", 5.0F, 1.0F);
        }
    }
}
