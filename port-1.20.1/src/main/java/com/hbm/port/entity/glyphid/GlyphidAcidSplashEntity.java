package com.hbm.port.entity.glyphid;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Port of the sulphuric acid use of {@code com.hbm.entity.projectile.EntityChemical}: the
 * behemoth's acid spray, registry id {@code hbm:entity_chemthrower_splash}.
 *
 * <p>Only {@code Fluids.SULFURIC_ACID} is reproduced, hence no fluid id data watcher and no
 * per-trait branching. For that fluid the original {@code EntityChemical} is a liquid-style
 * throwable: {@code throwForce 1.5}, gravity 0.03, air drag 0.99, water drag 0.8, maximum age
 * 600. On an entity it applies the {@code FT_Corrosive(50)} effect of the corrosive trait, which
 * is {@code 50 / 50 = 1} acid damage through {@code attackEntityFromIgnoreIFrame}, and
 * extinguishes the victim; on a block it simply dies. It passes through entities and only dies on
 * blocks, exactly like the original impact handler.</p>
 *
 * <p>Substitutions: armour suit damage ({@code ArmorUtil.damageSuit}) and the fluid particle
 * effects need unported systems and are skipped.</p>
 */
public class GlyphidAcidSplashEntity extends GlyphidProjectile {
    /** {@code FT_Corrosive(50).getRating() / 50F}. */
    public static final float CORROSIVE_DAMAGE = 50F / 50F;
    /** {@code EntityChemical.getMaxAge()} for {@code ChemicalStyle.LIQUID}. */
    public static final int LIQUID_MAX_AGE = 600;
    /** {@code EntityThrowableNT.throwForce()} for the chemical spray. */
    public static final float THROW_FORCE = 1.5F;
    /** {@code EntityChemical.getGravityVelocity()} for a liquid. */
    public static final float GRAVITY = 0.03F;
    /** {@code EntityChemical.getAirDrag()} for a liquid. */
    public static final float AIR_DRAG = 0.99F;
    /** {@code EntityChemical.getWaterDrag()} for a liquid. */
    public static final float WATER_DRAG = 0.8F;

    public GlyphidAcidSplashEntity(EntityType<? extends GlyphidAcidSplashEntity> type, Level level) {
        super(type, level);
        this.fireImmune();
    }

    public GlyphidAcidSplashEntity(EntityType<? extends GlyphidAcidSplashEntity> type, LivingEntity thrower, Level level) {
        super(type, thrower.getX(), thrower.getY() + thrower.getEyeHeight(), thrower.getZ(), level);
        this.fireImmune();
        setOwner(thrower);
        shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0F, THROW_FORCE, 1.0F);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected float getAirDrag() {
        return AIR_DRAG;
    }

    @Override
    protected float getWaterDrag() {
        return WATER_DRAG;
    }

    @Override
    protected float getGravity() {
        return GRAVITY;
    }

    @Override
    protected int getMaxAge() {
        return LIQUID_MAX_AGE;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (this.level().isClientSide) return;
        if (!(hit.getEntity() instanceof LivingEntity living)) return;
        GlyphidDamage.attackIgnoreIFrame(living,
                GlyphidDamage.acidPlayer(this.level(), this, getOwner()), CORROSIVE_DAMAGE);
        living.clearFire();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!this.level().isClientSide) discard();
    }
}
