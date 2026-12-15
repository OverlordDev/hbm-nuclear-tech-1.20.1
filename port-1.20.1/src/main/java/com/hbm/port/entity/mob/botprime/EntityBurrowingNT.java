package com.hbm.port.entity.mob.botprime;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.botprime.EntityBurrowingNT} (deprecated in the original).
 *
 * <p>Original values kept: the half-height eye height of the original has no hook in 1.20.1 ({@code getEyeHeight} is final)
 * and is dropped, no fall damage state, no ladder
 * climbing, and {@code moveEntityWithHeading} drag selection (air drag outside opaque blocks and
 * water, ground drag otherwise, scaled by 0.9 for non-head segments). BOT Prime itself sets
 * {@code noPhysics} and no gravity, so the travel override only has to reproduce the drag
 * multiplication the original applies after {@code moveEntity}.</p>
 *
 * <p>Substitutions: the 1.7.10 {@code moveFlying(strafe, forward, 0.02F)} input is the vanilla
 * {@code travel} input (zero for the worm, whose movement is set directly by the segment logic);
 * the inside-opaque test becomes a bounding-box collision test, the closest 1.20.1 equivalent of
 * {@code isEntityInsideOpaqueBlock}.</p>
 */
public abstract class EntityBurrowingNT extends Monster {
    protected float dragInAir;
    protected float dragInGround;

    protected EntityBurrowingNT(EntityType<? extends EntityBurrowingNT> type, Level level) {
        super(type, level);
    }

    /** {@code getIsHead()}: only the prime head answers true. */
    public boolean getIsHead() {
        return false;
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVec) {
        // Original EntityBurrowingNT has no ladder state; Mob travel consults onClimbable only.
        super.travel(travelVec);
        float drag = this.dragInGround;
        if (!insideOpaqueBlock() && !isInWater() && !isInLava()) {
            drag = this.dragInAir;
        }
        if (!getIsHead()) drag *= 0.9F;
        setDeltaMovement(getDeltaMovement().scale(drag));
    }

    /** {@code isEntityInsideOpaqueBlock} approximation: the hitbox intersects solid geometry. */
    protected boolean insideOpaqueBlock() {
        return !this.level().noCollision(this, getBoundingBox());
    }
}
