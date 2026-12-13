package com.hbm.port.entity.glyphid;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared 1.7.10 {@code EntityThrowableNT} movement for the two glyphid acid projectiles.
 *
 * <p>The original throwables integrate their own motion: a per-type air drag
 * ({@code getAirDrag()}), a per-type gravity ({@code getGravityVelocity()}) and no vanilla
 * drag/water handling. 1.20.1 {@code ThrowableProjectile} always scales by 0.99 and its drag is
 * not overridable, so {@link #tick()} is the original loop, with the 1.20.1
 * {@code ProjectileUtil} hit scan standing in for {@code doHitscan} and
 * {@code getEntitiesWithinAABBExcludingEntity}.</p>
 */
public abstract class GlyphidProjectile extends ThrowableProjectile {
    protected GlyphidProjectile(EntityType<? extends GlyphidProjectile> type, Level level) {
        super(type, level);
    }

    protected GlyphidProjectile(EntityType<? extends GlyphidProjectile> type, double x, double y, double z, Level level) {
        super(type, x, y, z, level);
    }

    /** {@code getAirDrag()}. */
    protected float getAirDrag() {
        return 1.0F;
    }

    /** {@code getWaterDrag()}. */
    protected float getWaterDrag() {
        return 0.8F;
    }

    /** 0 means the original had no age limit. */
    protected int getMaxAge() {
        return 0;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity != getOwner() && super.canHitEntity(entity);
    }

    @Override
    public void tick() {
        baseTick();
        Vec3 motion = getDeltaMovement();
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
            if (isRemoved()) return;
        }

        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        updateRotation();
        float drag = isInWater() ? getWaterDrag() : getAirDrag();
        setDeltaMovement(motion.scale(drag).add(0D, -getGravity(), 0D));

        int maxAge = getMaxAge();
        if (maxAge > 0 && this.tickCount > maxAge) discard();
    }
}
