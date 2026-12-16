package com.hbm.port.entity.fx;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.bomb.multi.BombMultiRegistration;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code EntityDisperserCanister}: thrown canister carrying a synced fluid id and item
 * type id. On explosion it spawns the ported fluid mist (the existing {@link ChlorineMistEntity}
 * cloud) with area 10 x 5 and the original duration {@code temperature >= 100 ? 20 : 80}.
 */
public class DisperserCanisterEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> DATA_FLUID =
            SynchedEntityData.defineId(DisperserCanisterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ITEM =
            SynchedEntityData.defineId(DisperserCanisterEntity.class, EntityDataSerializers.INT);

    public DisperserCanisterEntity(EntityType<? extends DisperserCanisterEntity> type, Level level) {
        super(type, level);
    }

    public DisperserCanisterEntity(Level level, LivingEntity thrower) {
        super(FxEntityRegistration.DISPERSER.get(), thrower, level);
    }

    public DisperserCanisterEntity(Level level, double x, double y, double z) {
        this(FxEntityRegistration.DISPERSER.get(), level);
        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FLUID, 0);
        this.entityData.define(DATA_ITEM, 0);
    }

    public DisperserCanisterEntity setFluid(int id) {
        this.entityData.set(DATA_FLUID, id);
        return this;
    }

    public DisperserCanisterEntity setType(int id) {
        this.entityData.set(DATA_ITEM, id);
        return this;
    }

    public HbmFluid getFluid() { return HbmFluids.fromId(this.entityData.get(DATA_FLUID)); }

    public Item getItemType() {
        Item item = BuiltInRegistries.ITEM.byId(this.entityData.get(DATA_ITEM));
        return item == null ? Items.AIR : item;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) this.explode();
    }

    public void explode() {
        if (this.level().isClientSide || this.isRemoved()) return;
        ChlorineMistEntity mist = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), this.level());
        mist.setPos(this.getX(), this.getY(), this.getZ());
        mist.setArea(10F, 5F);
        mist.setDuration(this.getFluid().getTemperature() >= 100 ? 20 : 80);
        this.level().addFreshEntity(mist);
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("fluid", this.entityData.get(DATA_FLUID));
        tag.putInt("item", this.entityData.get(DATA_ITEM));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setFluid(tag.getInt("fluid"));
        this.setType(tag.getInt("item"));
    }
}
