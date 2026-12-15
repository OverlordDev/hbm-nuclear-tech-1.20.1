package com.hbm.port.block.soyuz;

import com.hbm.port.machine.satellite.SatChip;
import com.hbm.port.machine.satellite.SatelliteRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

final class Flight extends Entity {
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(Flight.class, EntityDataSerializers.INT);
    final NonNullList<ItemStack> payload;
    int targetX, targetZ;
    boolean cargo;
    private double acceleration;

    Flight(EntityType<? extends Flight> type, Level level) {
        super(type, level);
        noCulling = true;
        payload = NonNullList.withSize(type == SoyuzRegistration.LAMBDA_FLIGHT.get() ? 1 : 18, ItemStack.EMPTY);
    }

    @Override protected void defineSynchedData() { entityData.define(SKIN, 0); }
    int skin() { return entityData.get(SKIN); }
    void skin(int skin) { entityData.set(SKIN, skin); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 500_000; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        boolean descending = getType() == SoyuzRegistration.DESCENT.get();
        double vy = getDeltaMovement().y;
        if (descending) {
            if (vy > -0.2) vy -= 0.02;
            if (getY() > 600) setPos(getX(), 600, getZ());
        } else if (vy < 2) {
            acceleration += 0.00025;
            vy += acceleration;
        }
        setDeltaMovement(getDeltaMovement().x, vy, getDeltaMovement().z);
        setPos(position().add(getDeltaMovement()));
        if (descending) {
            if (!level().isEmptyBlock(blockPosition())) land();
            return;
        }
        if (getY() > 600) {
            deploy();
            discard();
        }
        if (getType() == SoyuzRegistration.SOYUZ_FLIGHT.get()) {
            AABB plume = new AABB(getX()-5, getY()-15, getZ()-5, getX()+5, getY(), getZ()+5);
            for (Entity e : level().getEntities(this, plume)) {
                e.setSecondsOnFire(15);
                e.hurt(damageSources().inFire(), 100F);
            }
        }
    }

    private void deploy() {
        ItemStack load = payload.get(0);
        if (cargo) {
            Flight descent = new Flight(SoyuzRegistration.DESCENT.get(), level());
            descent.skin(skin());
            for (int i = 0; i < payload.size(); i++) descent.payload.set(i, payload.get(i));
            descent.setPos(targetX + 0.5, 600, targetZ + 0.5);
            level().getChunk(targetX >> 4, targetZ >> 4);
            level().addFreshEntity(descent);
        } else if (load.getItem() instanceof SatChip) {
            SatelliteRegistry.orbit(level(), load, SatChip.frequency(load), getX(), getY(), getZ());
        }
    }

    private void land() {
        var pos = blockPosition().above();
        level().setBlockAndUpdate(pos, SoyuzRegistration.CAPSULE.get().defaultBlockState());
        if (level().getBlockEntity(pos) instanceof SoyuzInventory capsule && capsule.layout == Layout.CAPSULE) {
            for (int i = 0; i < 18; i++) capsule.setItem(i, payload.get(i));
            capsule.setItem(18, new ItemStack(SoyuzRegistration.ROCKETS.get(skin()).get()));
        }
        discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        skin(tag.getInt("skin"));
        cargo = tag.getInt("mode") == 1;
        targetX = tag.getInt("targetX");
        targetZ = tag.getInt("targetZ");
        ContainerHelper.loadAllItems(tag, payload);
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("skin", skin());
        tag.putInt("mode", cargo ? 1 : 0);
        tag.putInt("targetX", targetX);
        tag.putInt("targetZ", targetZ);
        ContainerHelper.saveAllItems(tag, payload);
    }
}
