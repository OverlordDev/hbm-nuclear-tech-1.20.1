package com.hbm.port.block.bomb.nuke;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityCloudFleija}, {@code EntityCloudSolinium} and
 * {@code EntityCloudFleijaRainbow}.
 *
 * <p>All three originals were lifetime and scale markers for a client-side billboard renderer:
 * {@code age++}, {@code scale++}, removal once {@code age >= maxAge}, a lightning bolt at
 * {@code y + 200} every tick for the solinium and rainbow variants, and a 25,000 block render
 * range. The data half is kept exactly - max age, age, scale and the variant - and the entity ids
 * are the original {@code entity_cloud_fleija} / {@code entity_cloud_rainbow}, with
 * {@code entity_cloud_solinium} for {@code EntityCloudSolinium} because 1.7.10 registered the
 * solinium cloud under the rainbow id by mistake and 1.20.1 requires unique names. No renderer is
 * registered; documented in {@code merge/bombs2/NOTES.md}.</p>
 */
public class NukeCloud extends Entity {
    /** The three original entity classes. */
    public enum CloudType { FLEIJA, SOLINIUM, RAINBOW }

    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(NukeCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MAX_AGE =
            SynchedEntityData.defineId(NukeCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SCALE =
            SynchedEntityData.defineId(NukeCloud.class, EntityDataSerializers.INT);

    public NukeCloud(EntityType<? extends NukeCloud> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public NukeCloud(EntityType<? extends NukeCloud> type, Level level, CloudType cloudType, int maxAge) {
        this(type, level);
        this.setCloudType(cloudType);
        this.setMaxAge(maxAge);
    }

    public void setCloudType(CloudType type) { this.entityData.set(DATA_TYPE, type.ordinal()); }
    public CloudType getCloudType() { return CloudType.values()[this.entityData.get(DATA_TYPE)]; }
    public void setMaxAge(int maxAge) { this.entityData.set(DATA_MAX_AGE, maxAge); }
    public int getMaxAge() { return this.entityData.get(DATA_MAX_AGE); }
    public int getScale() { return this.entityData.get(DATA_SCALE); }
    /** The original {@code age} field, incremented by {@link #tick()} (not {@code tickCount}). */
    private int age;
    public int getAge() { return this.age; }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, CloudType.FLEIJA.ordinal());
        this.entityData.define(DATA_MAX_AGE, 100);
        this.entityData.define(DATA_SCALE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        // The original incremented age and scale on both sides, then died on the server.
        this.entityData.set(DATA_SCALE, this.getScale() + 1);
        this.age++;
        if (!this.level().isClientSide) {
            if (this.getCloudType() == CloudType.SOLINIUM || this.getCloudType() == CloudType.RAINBOW) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(this.level());
                if (bolt != null) {
                    bolt.moveTo(this.getX(), this.getY() + 200D, this.getZ());
                    this.level().addFreshEntity(bolt);
                }
            }
            if (this.age >= this.getMaxAge()) this.discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("cloudType", this.getCloudType().ordinal());
        tag.putInt("maxAge", this.getMaxAge());
        tag.putInt("age", this.age);
        tag.putInt("scale", this.getScale());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setCloudType(CloudType.values()[tag.getInt("cloudType")]);
        this.setMaxAge(tag.getInt("maxAge"));
        this.age = tag.getInt("age");
        this.entityData.set(DATA_SCALE, tag.getInt("scale"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
}
