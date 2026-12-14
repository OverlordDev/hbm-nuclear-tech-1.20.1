package com.hbm.port.entity.glyphid;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/**
 * Port of the sulphuric acid use of {@code com.hbm.entity.effect.EntityMist}, the cloud the
 * behemoth leaves behind when it dies, extended with the Brenda pheromone type. Registry id
 * {@code hbm:entity_mist}.
 *
 * <p>Original call: {@code setType(Fluids.SULFURIC_ACID)}, {@code setArea(10, 4)},
 * {@code setDuration(120)}. For that fluid the original cloud applies
 * {@code FT_Corrosive(50)} every tick to every living entity inside:
 * {@code 50 / 60 = 0.8333} acid damage through {@code attackEntityFromIgnoreIFrame}, plus the
 * extinguishing check (a liquid below 50 degrees that is not flammable extinguishes).
 * The cloud does not move, has no gravity and is not pickable. {@link #setPheromone()} switches
 * it to {@code Fluids.PHEROMONE}, which applies the original glyphid buffs instead
 * (speed/haste II, strength II, regeneration I, resistance I and fire resistance I for 60 s,
 * regeneration for 2 s).</p>
 *
 * <p>Substitutions: the fluid id data watcher becomes a boolean type, the client particle tower
 * ({@code MainRegistry.proxy.effectNT}) is not ported, and the armour suit damage
 * ({@code ArmorUtil.damageSuit}) needs the unported armour hazard API.</p>
 */
public class GlyphidAcidMistEntity extends Entity {
    /** {@code FT_Corrosive(50).getRating() / 60F} for the cloud. */
    public static final float CLOUD_DAMAGE = 50F / 60F;
    private float width = 10F;
    private float height = 4F;
    private int maxAge = 150;
    private boolean pheromone;

    public GlyphidAcidMistEntity(EntityType<? extends GlyphidAcidMistEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * Switches the cloud to the {@code Fluids.PHEROMONE} behaviour of the original
     * {@code EntityMist}: glyphids inside receive speed II, haste II, regeneration I, resistance I,
     * strength II and fire resistance I, with the original 60/2 second durations.
     */
    public GlyphidAcidMistEntity setPheromone() {
        this.pheromone = true;
        return this;
    }

    public boolean isPheromone() {
        return this.pheromone;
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

    public int getDuration() {
        return this.maxAge;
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
        if (this.pheromone) {
            for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, getBoundingBox())) {
                if (!(living instanceof EntityGlyphid)) continue;
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 1));
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60 * 20, 1));
                living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 2 * 20, 0));
                living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60 * 20, 0));
                living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60 * 20, 1));
                living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60 * 20, 0));
            }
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
        tag.putBoolean("pheromone", this.pheromone);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setArea(tag.getFloat("width"), tag.getFloat("height"));
        this.pheromone = tag.getBoolean("pheromone");
    }
}
