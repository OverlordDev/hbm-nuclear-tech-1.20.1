package com.hbm.port.machine.turret;

import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Mustard-gas branch of {@code com.hbm.entity.effect.EntityMist} as spawned by
 * {@code ItemAmmoArty.MUSTARD} (fluids traits: gaseous, polluting, and the original toxin entries
 * {@code ToxinDirectDamage(cloud, 4F, 10, GAS_BLISTERING, false)} plus
 * {@code ToxinEffects(GAS_BLISTERING, true) -> wither 100/1, confusion 100/0}).
 * The port already assigns {@code entity_mist}, {@code entity_chlorine_mist} and
 * {@code entity_phosgene_mist} to the other branches, so this slice registers
 * {@code hbm:entity_mustard_mist}. The original quadrant scan box and the 150 tick default
 * duration are kept; the client particle tower remains an unported visual.
 */
public class MustardGasMistEntity extends Entity {
    public static final float TOXIN_DAMAGE = 4F;
    public static final int TOXIN_DELAY = 10;
    public static final int DEFAULT_DURATION = 150;

    private float width = 1F;
    private float height = 1F;
    private int maxAge = DEFAULT_DURATION;

    public MustardGasMistEntity(EntityType<? extends MustardGasMistEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public MustardGasMistEntity setArea(float width, float height) {
        this.width = width;
        this.height = height;
        this.refreshDimensions();
        return this;
    }

    public MustardGasMistEntity setDuration(int duration) {
        this.maxAge = duration;
        return this;
    }

    public float getWidth() { return this.width; }
    public float getHeight() { return this.height; }
    public int getDuration() { return this.maxAge; }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.width, this.height);
    }

    @Override
    protected void defineSynchedData() { }

    /** {@code EntityMist} scan box: {@code boundingBox.copy().offset(-width/2, 0, -width/2)}. */
    public AABB affectedArea() {
        return this.getBoundingBox().move(-this.width / 2D, 0D, -this.width / 2D);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount >= this.maxAge) {
            this.discard();
            return;
        }
        double intensity = 1D - (double) this.tickCount / (double) this.maxAge;
        for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, this.affectedArea())) {
            affect(living, intensity);
        }
    }

    private void affect(LivingEntity living, double intensity) {
        // ToxinDirectDamage(cloud, 4F, 10, GAS_BLISTERING, false)
        if (!ArmorUtil.isProtectedFromToxin(living, HazardClass.GAS_BLISTERING)) {
            if (this.level().getGameTime() % TOXIN_DELAY == 0L) {
                float amount = (float) (TOXIN_DAMAGE * intensity);
                if (amount > 0F) {
                    DamageSource cloud = ChlorineMistEntity.cloud(this.level());
                    if (!living.hurt(cloud, amount) && living.invulnerableTime > living.invulnerableDuration / 2) {
                        living.invulnerableTime = 0;
                        living.hurt(cloud, amount);
                    }
                }
            }
        }
        // ToxinEffects(GAS_BLISTERING, true): full-body protection needs mask and hazmat suit.
        boolean mask = ArmorUtil.hasAllProtection(living, HazardClass.GAS_BLISTERING);
        if (mask) ArmorUtil.damageGasMaskFilter(living, 1);
        if (mask && ArmorUtil.checkForHazmat(living)) return;
        living.addEffect(new MobEffectInstance(MobEffects.WITHER, (int) (100D * intensity), 1));
        living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, (int) (100D * intensity), 0));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("width", this.width);
        tag.putFloat("height", this.height);
        tag.putInt("maxAge", this.maxAge);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.maxAge = tag.contains("maxAge") ? tag.getInt("maxAge") : DEFAULT_DURATION;
        this.setArea(tag.getFloat("width"), tag.getFloat("height"));
    }

    public static EntityType<MustardGasMistEntity> createType() {
        return EntityType.Builder.<MustardGasMistEntity>of(MustardGasMistEntity::new, MobCategory.MISC)
                .sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(3)
                .build("entity_mustard_mist");
    }
}
