package com.hbm.port.entity.mob;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Port of the phosgene branch of {@code com.hbm.entity.effect.EntityMist} as spawned by
 * {@code EntityCreeperPhosgene}: {@code setType(Fluids.PHOSGENE)}, {@code setArea(10, 5)},
 * {@code setDuration(150)}.
 *
 * <p>Phosgene's original traits are gaseous, polluting (POISON_EXTREME, not applied by
 * {@code EntityMist.affect}) and toxic with
 * {@code ToxinDirectDamage(ModDamageSource.cloud, 4F, 20, GAS_LUNG)}: every 20 world ticks the
 * cloud deals {@code 4 * intensity} cloud damage to every living entity in its box, where
 * {@code intensity = 1 - ticksExisted / maxAge}. The scanned box keeps the original quadrant
 * quirk (the entity box shifted by {@code (-width/2, 0, -width/2)}).</p>
 *
 * <p>Deviations, following the chlorine mist precedent: the port already registers
 * {@code hbm:entity_mist} for the glyphid acid cloud, so this slice registers its own
 * {@code hbm:entity_phosgene_mist} instead of changing that entity; the GAS_LUNG gas-mask
 * protection is not ported; the client particle tower is not reimplemented (the cloud is
 * invisible on the client, like the ported acid and chlorine mists).</p>
 */
public class EntityPhosgeneMist extends Entity {
    /** {@code ModDamageSource.cloud}: data/hbm/damage_type/cloud.json. */
    public static final ResourceKey<DamageType> CLOUD = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "cloud"));
    /** {@code ToxinDirectDamage.amount} for phosgene. */
    public static final float TOXIN_DAMAGE = 4F;
    public static final int TOXIN_INTERVAL = 20;
    /** {@code EntityMist.maxAge} default; the creeper sets 150 explicitly. */
    public static final int DEFAULT_DURATION = 150;

    private float width = 10F;
    private float height = 5F;
    private int maxAge = DEFAULT_DURATION;

    public EntityPhosgeneMist(EntityType<? extends EntityPhosgeneMist> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public EntityPhosgeneMist setArea(float width, float height) {
        this.width = width;
        this.height = height;
        refreshDimensions();
        return this;
    }

    public EntityPhosgeneMist setDuration(int duration) {
        this.maxAge = duration;
        return this;
    }

    public int getDuration() {
        return this.maxAge;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.width, this.height);
    }

    @Override
    protected void defineSynchedData() { }

    /** The original quadrant scan box. */
    public AABB affectedArea() {
        return getBoundingBox().move(-this.width / 2, 0, -this.width / 2);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount >= this.maxAge) {
            discard();
            return;
        }
        if (this.level().getGameTime() % TOXIN_INTERVAL != 0) return;
        double intensity = 1.0D - (double) this.tickCount / (double) this.maxAge;
        DamageSource cloud = cloudDamage();
        List<LivingEntity> affected = this.level().getEntitiesOfClass(LivingEntity.class, affectedArea());
        for (LivingEntity living : affected) {
            float amount = (float) (TOXIN_DAMAGE * intensity);
            if (amount <= 0) continue;
            if (!living.hurt(cloud, amount) && living.invulnerableTime > living.invulnerableDuration / 2) {
                living.invulnerableTime = 0;
                living.hurt(cloud, amount);
            }
        }
    }

    private DamageSource cloudDamage() {
        Holder<DamageType> holder = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(CLOUD);
        return new DamageSource(holder, this, this);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("width", this.width);
        tag.putFloat("height", this.height);
        tag.putInt("duration", this.maxAge);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setArea(tag.getFloat("width"), tag.getFloat("height"));
        this.maxAge = tag.getInt("duration");
    }
}
