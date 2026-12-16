package com.hbm.port.entity.fx;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityCloudTom}: age/scale marker for the 500 tick moonstone sky cloud, with the
 * original 1 x 4 default and 20 x 40 maxAge constructor sizes, fire immunity and bright render
 * override. The original set {@code lastLightningBolt = 2} every tick (a client sky-flash counter).
 */
public class CloudTomEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_MAX_AGE =
            SynchedEntityData.defineId(CloudTomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SCALE =
            SynchedEntityData.defineId(CloudTomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AGE =
            SynchedEntityData.defineId(CloudTomEntity.class, EntityDataSerializers.INT);

    public int age;

    public CloudTomEntity(EntityType<? extends CloudTomEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.age = 0;
    }

    public CloudTomEntity(EntityType<? extends CloudTomEntity> type, Level level, int maxAge) {
        this(type, level);
        this.setMaxAge(maxAge);
    }

    public CloudTomEntity(Level level, int maxAge) {
        this(FxEntityRegistration.CLOUD_TOM.get(), level, maxAge);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_MAX_AGE, 0);
        this.entityData.define(DATA_SCALE, 0);
        this.entityData.define(DATA_AGE, 0);
    }

    public void setMaxAge(int maxAge) { this.entityData.set(DATA_MAX_AGE, maxAge); }
    public int getMaxAge() { return this.entityData.get(DATA_MAX_AGE); }
    public int getScale() { return this.entityData.get(DATA_SCALE); }

    @Override
    public void tick() {
        super.tick();
        this.age++;
        this.entityData.set(DATA_AGE, this.age);
        this.entityData.set(DATA_SCALE, this.getScale() + 1);
        if (this.age >= this.getMaxAge()) this.discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.age = tag.getShort("age");
        if (tag.contains("maxAge")) this.setMaxAge(tag.getInt("maxAge"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putShort("age", (short) this.age);
        tag.putInt("maxAge", this.getMaxAge());
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return true; }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
