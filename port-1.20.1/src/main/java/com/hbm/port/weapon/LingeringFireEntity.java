package com.hbm.port.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.RegistryObject;

/**
 * Minimal port of {@code com.hbm.entity.effect.EntityFireLingering}, limited to the variants the
 * ported weapons spawn: diesel, balefire and phosphorus. The original balefire/phosphorus/black-fire
 * props are not ported; the balefire variant uses vanilla burn ticks as its closest equivalent. The
 * original {@code FlameCreator} particles are replaced by vanilla flame particles.
 *
 * <p>The original resized its own hitbox through a synced width/height. This port keeps the same
 * synced area values for the effect scan and uses the registered 2x1 hitbox.</p>
 */
public class LingeringFireEntity extends Entity {
    public static final RegistryObject<EntityType<LingeringFireEntity>> FIRE_LINGERING =
            BeamBulletEntity.ENTITY_TYPES.register("entity_fire_lingering",
                    () -> EntityType.Builder.<LingeringFireEntity>of(LingeringFireEntity::new, MobCategory.MISC)
                            .sized(2.0F, 1.0F)
                            .clientTrackingRange(10)
                            .updateInterval(10)
                            .build("entity_fire_lingering"));

    /** {@code EntityFireLingering.TYPE_DIESEL}. */
    public static final int TYPE_DIESEL = 0;
    /** {@code EntityFireLingering.TYPE_BALEFIRE}; used by the balefire flamethrower fuels. */
    public static final int TYPE_BALEFIRE = 1;
    /** {@code EntityFireLingering.TYPE_PHOSPHORUS}; used by the white phosphorus grenade. */
    public static final int TYPE_PHOSPHORUS = 2;
    /** {@code EntityFireLingering.TYPE_BLACK}; used by the .35-800 black-lightning round. */
    public static final int TYPE_BLACK = 3;

    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(LingeringFireEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_WIDTH =
            SynchedEntityData.defineId(LingeringFireEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT =
            SynchedEntityData.defineId(LingeringFireEntity.class, EntityDataSerializers.FLOAT);

    private int maxAge = 150;

    public LingeringFireEntity(EntityType<? extends LingeringFireEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public LingeringFireEntity(Level level) {
        this(FIRE_LINGERING.get(), level);
    }

    public LingeringFireEntity setArea(float width, float height) {
        this.entityData.set(DATA_WIDTH, width);
        this.entityData.set(DATA_HEIGHT, height);
        return this;
    }

    public LingeringFireEntity setDuration(int duration) { this.maxAge = duration; return this; }
    public LingeringFireEntity setType(int type) { this.entityData.set(DATA_TYPE, type); return this; }
    public int getFireType() { return this.entityData.get(DATA_TYPE); }
    public float getWidth() { return this.entityData.get(DATA_WIDTH); }
    public float getHeight() { return this.entityData.get(DATA_HEIGHT); }
    public int getDuration() { return this.maxAge; }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, TYPE_DIESEL);
        this.entityData.define(DATA_WIDTH, 2.0F);
        this.entityData.define(DATA_HEIGHT, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        float width = this.getWidth();
        float height = this.getHeight();
        if (!this.level().isClientSide) {
            if (this.tickCount >= this.maxAge) {
                this.discard();
                return;
            }
            AABB area = new AABB(this.getX() - width / 2D, this.getY(), this.getZ() - width / 2D,
                    this.getX() + width / 2D, this.getY() + height, this.getZ() + width / 2D);
            for (Entity entity : this.level().getEntities(this, area)) {
                if (entity instanceof LivingEntity living) {
                    if (this.getFireType() == TYPE_DIESEL && living.getRemainingFireTicks() < 60) {
                        living.setRemainingFireTicks(60);
                    }
                    if (this.getFireType() == TYPE_BALEFIRE && living.getRemainingFireTicks() < 100) {
                        living.setRemainingFireTicks(100);
                    }
                    if (this.getFireType() == TYPE_PHOSPHORUS && living.getRemainingFireTicks() < 300) {
                        living.setRemainingFireTicks(300);
                    }
                    /* The original blackFire living NBT is unported; vanilla burn is its closest equivalent. */
                    if (this.getFireType() == TYPE_BLACK && living.getRemainingFireTicks() < 200) {
                        living.setRemainingFireTicks(200);
                    }
                } else {
                    entity.setSecondsOnFire(4);
                }
            }
        } else {
            for (int i = 0; i < (width >= 5F ? 2 : 1); i++) {
                double x = this.getX() - width / 2D + this.random.nextDouble() * width;
                double z = this.getZ() - width / 2D + this.random.nextDouble() * width;
                this.level().addParticle(ParticleTypes.FLAME, x, this.getY() + 0.1D, z, 0D, 0.01D, 0D);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("maxAge", this.maxAge);
        tag.putInt("fireType", this.getFireType());
        tag.putFloat("areaWidth", this.getWidth());
        tag.putFloat("areaHeight", this.getHeight());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.maxAge = tag.contains("maxAge") ? tag.getInt("maxAge") : 150;
        this.setType(tag.getInt("fireType"));
        if (tag.contains("areaWidth")) this.setArea(tag.getFloat("areaWidth"), tag.getFloat("areaHeight"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
