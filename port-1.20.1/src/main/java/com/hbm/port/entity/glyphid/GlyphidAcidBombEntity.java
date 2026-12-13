package com.hbm.port.entity.glyphid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Port of {@code com.hbm.entity.projectile.EntityAcidBomb}, the bombardier's lobbed acid round.
 *
 * <p>Registry id {@code hbm:entity_acid_bomb}. Gravity 0.04, air drag 1.0 (no drag at all), the
 * original 1.5 damage default and "glyphids are transparent to acid": the bomb only dies on a
 * block or on a non-glyphid victim, exactly like {@code onImpact}.</p>
 */
public class GlyphidAcidBombEntity extends GlyphidProjectile {
    /** {@code EntityAcidBomb.getGravityVelocity()}. */
    public static final float GRAVITY = 0.04F;
    /** {@code EntityAcidBomb.getAirDrag()}: the bomb keeps its speed in the air. */
    public static final float AIR_DRAG = 1.0F;
    public float damage = 1.5F;

    public GlyphidAcidBombEntity(EntityType<? extends GlyphidAcidBombEntity> type, Level level) {
        super(type, level);
    }

    public GlyphidAcidBombEntity(EntityType<? extends GlyphidAcidBombEntity> type, double x, double y, double z, Level level) {
        super(type, x, y, z, level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected float getGravity() {
        return GRAVITY;
    }

    @Override
    protected float getAirDrag() {
        return AIR_DRAG;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof EntityGlyphid) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (this.level().isClientSide) return;
        Entity victim = hit.getEntity();
        if (victim instanceof EntityGlyphid) return;
        victim.hurt(GlyphidDamage.acidPlayer(this.level(), this, getOwner()), this.damage);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!this.level().isClientSide) discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = tag.getFloat("damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("damage", this.damage);
    }
}
