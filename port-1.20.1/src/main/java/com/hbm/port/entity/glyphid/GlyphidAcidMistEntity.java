package com.hbm.port.entity.glyphid;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/**
 * Port of the sulphuric acid use of {@code com.hbm.entity.effect.EntityMist}, the cloud the
 * behemoth leaves behind when it dies. Registry id {@code hbm:entity_mist}.
 *
 * <p>Original call: {@code setType(Fluids.SULFURIC_ACID)}, {@code setArea(10, 4)},
 * {@code setDuration(120)}. For that fluid the original cloud applies
 * {@code FT_Corrosive(50)} every tick to every living entity inside:
 * {@code 50 / 60 = 0.8333} acid damage through {@code attackEntityFromIgnoreIFrame}, plus the
 * extinguishing check (a liquid below 50 degrees that is not flammable extinguishes).
 * The cloud does not move, has no gravity and is not pickable.</p>
 *
 * <p>Substitutions: the fluid id data watcher becomes fixed acid, the client particle tower
 * ({@code MainRegistry.proxy.effectNT}) is not ported, and the armour suit damage
 * ({@code ArmorUtil.damageSuit}) needs the unported armour hazard API.</p>
 */
public class GlyphidAcidMistEntity extends Entity {
    /** {@code FT_Corrosive(50).getRating() / 60F} for the cloud. */
    public static final float CLOUD_DAMAGE = 50F / 60F;
    private float width = 10F;
    private float height = 4F;
    private int maxAge = 150;

    public GlyphidAcidMistEntity(EntityType<? extends GlyphidAcidMistEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public GlyphidAcidMistEntity setArea(float width, float height) {
        this.width = width;
        this.height = height;
        refreshDimensions();
        return this;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.width, this.height);
    }

    public GlyphidAcidMistEntity setDuration(int duration) {
        this.maxAge = duration;
        return this;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount >= this.maxAge) {
            discard();
            return;
        }
        List<LivingEntity> affected = this.level().getEntitiesOfClass(LivingEntity.class, getBoundingBox());
        for (LivingEntity living : affected) {
            GlyphidDamage.attackIgnoreIFrame(living, GlyphidDamage.acid(this.level()), CLOUD_DAMAGE);
            living.clearFire();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("width", this.width);
        tag.putFloat("height", this.height);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setArea(tag.getFloat("width"), tag.getFloat("height"));
    }
}
