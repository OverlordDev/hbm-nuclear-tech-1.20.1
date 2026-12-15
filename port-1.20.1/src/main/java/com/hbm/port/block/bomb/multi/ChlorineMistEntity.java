package com.hbm.port.block.bomb.multi;

import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.entity.glyphid.GlyphidDamage;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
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
 * Chlorine branch of {@code com.hbm.entity.effect.EntityMist} as spawned by
 * {@code BlockBombMulti.igniteTestBomb}: {@code setType(Fluids.CHLORINE)},
 * {@code setArea(gasCloud * 15F / 50F, gasCloud * 7.5F / 50F)}, default {@code maxAge = 150},
 * positioned at {@code x+0.5, y+0.5, z+0.5}.
 *
 * <p>The port already registers {@code hbm:entity_mist} for the glyphid acid cloud
 * ({@code GlyphidAcidMistEntity}), so this slice registers its own chlorine-only entity type
 * {@code hbm:entity_chlorine_mist} instead of editing the glyphid slice.</p>
 *
 * <p>Chlorine's fluid traits in the ported {@code HbmFluids.CHLORINE} are {@code GASEOUS} and
 * {@code FT_Corrosive(25)}; the original setup pass additionally attaches
 * {@code FT_Toxin -> ToxinDirectDamage(ModDamageSource.cloud, 2F, 20, HazardClass.GAS_LUNG, false)}.
 * Per tick, for every living entity in the scanned box, with
 * {@code intensity = 1 - ticksExisted / maxAge}:</p>
 * <ul>
 *   <li>{@code FT_Corrosive(25)}: {@code 25 / 60} damage through
 *       {@code attackEntityFromIgnoreIFrame(ModDamageSource.acid)}, i.e. the ported
 *       {@link GlyphidDamage#acid} source every tick;</li>
 *   <li>{@code ToxinDirectDamage}: when {@code totalWorldTime % 20 == 0}, {@code 2F * intensity}
 *       damage through {@code ModDamageSource.cloud} - the slice-local bypassing
 *       {@code hbm:cloud} damage type ({@code bypasses_armor} and {@code bypasses_effects}, the
 *       1.20.1 equivalent of {@code setDamageIsAbsolute()}).</li>
 * </ul>
 *
 * <p>Original quirks kept:</p>
 * <ul>
 *   <li>The scan box is the entity's own bounding box shifted by
 *       {@code (-width/2, 0, -width/2)} ({@code aabb.offset(-this.width / 2, 0, -this.width / 2)}
 *       in the 1.7.10 source). With the box centred on the cloud position this is the
 *       {@code [x-width, x] x [y, y+height] x [z-width, z]} quadrant, so only entities in that
 *       quadrant take damage. It is reproduced verbatim by {@link #affectedArea()}.</li>
 *   <li>Non-living entities are ignored (the original {@code affect} only acts when the entity is
 *       an {@code EntityLivingBase}).</li>
 * </ul>
 *
 * <p>The toxin branch runs the original {@code FT_Toxin.ToxinEntry.isProtected} check through
 * {@link ArmorUtil#isProtectedFromToxin}: a wearer protected against {@code GAS_LUNG} takes no
 * toxin damage and the fitted filter (or its helmet attachment's) takes one point. The corrosion
 * branch and the suit damage stay as they were. The client-side particle tower
 * ({@code MainRegistry.proxy.effectNT}, {@code "tower"} particles in the fluid colour) is not
 * reimplemented: the cloud entity itself is invisible on the client, like the ported acid mist.</p>
 */
public class ChlorineMistEntity extends Entity {
    /** {@code ModDamageSource.cloud}: data/hbm/damage_type/cloud.json. */
    public static final ResourceKey<DamageType> CLOUD = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "cloud"));
    /** {@code FT_Corrosive(25).getRating() / 60F}. */
    public static final float CORROSION_DAMAGE = 25F / 60F;
    /** {@code ToxinDirectDamage.amount} for chlorine. */
    public static final float TOXIN_DAMAGE = 2F;
    /** {@code ToxinDirectDamage.delay} for chlorine: 2 damage every 20 ticks. */
    public static final int TOXIN_DELAY = 20;
    /** {@code EntityMist.maxAge} default. */
    public static final int DEFAULT_DURATION = 150;

    private float width = 1F;
    private float height = 1F;
    private int maxAge = DEFAULT_DURATION;

    public ChlorineMistEntity(EntityType<? extends ChlorineMistEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** {@code EntityMist.setArea(float width, float height)}. */
    public ChlorineMistEntity setArea(float width, float height) {
        this.width = width;
        this.height = height;
        this.refreshDimensions();
        return this;
    }

    /** {@code EntityMist.setDuration(int duration)}. */
    public ChlorineMistEntity setDuration(int duration) {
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

    /**
     * The box the original scanned: {@code boundingBox.copy().offset(-width/2, 0, -width/2)}.
     * See the class javadoc - the quadrant shift is an original quirk, not an accident.
     */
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
        float intensity = 1F - (float) this.tickCount / (float) this.maxAge;
        for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, this.affectedArea())) {
            affect(living, intensity);
        }
    }

    /** {@code EntityMist.affect} for the chlorine traits. */
    private void affect(LivingEntity living, float intensity) {
        // FT_Corrosive(25): attackEntityFromIgnoreIFrame(living, ModDamageSource.acid, rating / 60F)
        GlyphidDamage.attackIgnoreIFrame(living, GlyphidDamage.acid(this.level()), CORROSION_DAMAGE);
        // FT_Toxin -> ToxinDirectDamage(cloud, 2F, 20, GAS_LUNG, false): protected wearers are
        // spared and spend one filter point instead (ArmorUtil.isProtectedFromToxin).
        if (ArmorUtil.isProtectedFromToxin(living, HazardClass.GAS_LUNG)) return;
        if (this.level().getGameTime() % TOXIN_DELAY == 0L) {
            living.hurt(cloud(this.level()), TOXIN_DAMAGE * intensity);
        }
    }

    /** {@code new DamageSource(ModDamageSource.cloud)}. */
    public static DamageSource cloud(Level level) {
        Holder<DamageType> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(CLOUD);
        return new DamageSource(holder);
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
}
