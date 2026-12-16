package com.hbm.port.entity.fx;

import com.hbm.port.material.Components;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of {@code EntityCog} ({@code entity_stray_cog}): meta 0 picks up {@code gear_large}, else the steel gear. */
public class CogEntity extends StrayProjectileEntity {
    private static final EntityDataAccessor<Integer> DATA_META =
            SynchedEntityData.defineId(CogEntity.class, EntityDataSerializers.INT);

    public CogEntity(EntityType<? extends CogEntity> type, Level level) {
        super(type, level);
    }

    public CogEntity(EntityType<? extends CogEntity> type, Level level, double x, double y, double z) {
        super(type, level, x, y, z);
    }

    public CogEntity(Level level, double x, double y, double z) {
        this(FxEntityRegistration.COG.get(), level, x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_META, 0);
    }

    @Override
    public CogEntity setOrientation(int rot) {
        super.setOrientation(rot);
        return this;
    }

    public CogEntity setMeta(int meta) {
        this.entityData.set(DATA_META, meta);
        return this;
    }

    public int getMeta() { return this.entityData.get(DATA_META); }
    @Override protected void setMetaValue(int meta) { this.setMeta(meta); }
    @Override protected int readMeta() { return this.getMeta(); }

    @Override
    protected ItemStack pickupStack() {
        return new ItemStack(this.getMeta() == 0 ? Components.GEAR_LARGE.get() : Components.GEAR_LARGE_STEEL.get());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("meta", this.getMeta());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setMeta(tag.getInt("meta"));
    }
}
