package com.hbm.port.entity.train;

import com.hbm.port.block.rails.RailVec3;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityRailCarRidable}: a cargo car with a driver seat and dynamically
 * spawned passenger-seat dummy entities. {@code getCurrentSpeed} is called once per
 * world tick by the LTU; the 1.20.1 rider forward input is {@code Player.zza}
 * (the original {@code moveForward}).
 */
public abstract class EntityRailCarRidable extends EntityRailCarCargo {
    public double engineSpeed;
    public SeatDummyEntity[] passengerSeats;

    protected EntityRailCarRidable(EntityType<? extends EntityRailCarRidable> type, Level level) {
        super(type, level);
        this.passengerSeats = new SeatDummyEntity[getPassengerSeats().length];
    }

    /** Linear speed added per tick when using powered movement. */
    public abstract double getPoweredAcceleration();
    /** Multiplier on the speed with no player in the train or with the parking brake active. */
    public abstract double getPassivBrake();
    /** The parking brake can be toggled, assuming a player is present, otherwise it is implicitly ON. */
    public abstract boolean shouldUseEngineBrake(Player player);
    /** The max speed the engine can provide in both directions. */
    public abstract double getMaxPoweredSpeed();
    /** Whether the engine is turned on. */
    public abstract boolean canAccelerate();
    /** Called every tick if acceleration is successful. */
    public void consumeFuel() { }
    /** Additive to the engine speed caused by uneven surfaces. */
    public double getGravitySpeed() { return 0.0D; }
    /** 1.7.10 rider sitting pose flag; only the client packet hack used it, kept for parity. */
    public boolean shouldRiderSit() { return true; }

    @Override
    public double getCurrentSpeed() {
        Entity passenger = getFirstPassenger();
        if (passenger instanceof Player player) {
            if (canAccelerate()) {
                if (player.zza > 0.0F) {
                    engineSpeed += getPoweredAcceleration();
                    consumeFuel();
                } else if (player.zza < 0.0F) {
                    engineSpeed -= getPoweredAcceleration();
                    consumeFuel();
                } else if (shouldUseEngineBrake(player)) {
                    engineSpeed *= getPassivBrake();
                } else {
                    consumeFuel();
                }
            } else {
                engineSpeed *= getPassivBrake();
            }
        } else {
            engineSpeed *= getPassivBrake();
        }
        double maxSpeed = getMaxPoweredSpeed();
        engineSpeed = Math.max(-maxSpeed, Math.min(maxSpeed, engineSpeed));
        return engineSpeed + getGravitySpeed();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (tryCouple(player, hand)) return InteractionResult.SUCCESS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        int nearestSeat = getNearestSeat(player);
        if (nearestSeat == -1) {
            player.startRiding(this, true);
        } else if (nearestSeat >= 0) {
            SeatDummyEntity dummySeat = new SeatDummyEntity(level(), this, nearestSeat);
            RailVec3 seat = getPassengerSeats()[nearestSeat];
            seat.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
            dummySeat.setPos(renderX + seat.x, renderY + seat.y - 1.0D, renderZ + seat.z);
            passengerSeats[nearestSeat] = dummySeat;
            level().addFreshEntity(dummySeat);
            player.startRiding(dummySeat, true);
        }
        return InteractionResult.SUCCESS;
    }

    public int getNearestSeat(Player player) {
        double nearestDist = Double.POSITIVE_INFINITY;
        int nearestSeat = -3;
        RailVec3[] seats = getPassengerSeats();
        Vec3 lookDir = player.getViewVector(1.0F).multiply(2.0D, 2.0D, 2.0D);
        Vec3 eye = player.getEyePosition();
        double lookX = eye.x + lookDir.x;
        double lookY = eye.y + lookDir.y;
        double lookZ = eye.z + lookDir.z;
        for (int i = 0; i < seats.length; i++) {
            RailVec3 seat = seats[i];
            if (seat == null) continue;
            if (passengerSeats[i] != null) continue;
            seat.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
            double x = renderX + seat.x;
            double y = renderY + seat.y;
            double z = renderZ + seat.z;
            double dx = lookX - x;
            double dy = lookY - y;
            double dz = lookZ - z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearestSeat = i;
            }
        }
        if (getFirstPassenger() == null) {
            RailVec3 seat = getRiderSeatPosition();
            seat.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
            double x = renderX + seat.x;
            double y = renderY + seat.y;
            double z = renderZ + seat.z;
            double dx = lookX - x;
            double dy = lookY - y;
            double dz = lookZ - z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearestSeat = -1;
            }
        }
        if (nearestDist > 180.0D) return -2;
        return nearestSeat;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        RailVec3[] seats = getPassengerSeats();
        for (int i = 0; i < passengerSeats.length; i++) {
            SeatDummyEntity seat = passengerSeats[i];
            if (seat != null) {
                if (!seat.isAlive() || seat.getFirstPassenger() == null) {
                    passengerSeats[i] = null;
                    seat.discard();
                } else {
                    RailVec3 rot = seats[i];
                    rot.rotateAroundX((float) (getXRot() * Math.PI / 180.0D));
                    rot.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
                    seat.setPos(renderX + rot.x, renderY + rot.y - 1.0D, renderZ + rot.z);
                }
            }
        }
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        RailVec3 offset = getRiderSeatPosition();
        offset.rotateAroundX((float) (getXRot() * Math.PI / 180.0D));
        offset.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
        moveFunction.accept(passenger, renderX + offset.x, renderY + offset.y, renderZ + offset.z);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity passenger = getFirstPassenger();
        return passenger instanceof LivingEntity living ? living : null;
    }

    @Override public boolean isPickable() { return !isRemoved(); }

    /** Relative position of the driver seat from the core. */
    public abstract RailVec3 getRiderSeatPosition();
    public abstract RailVec3[] getPassengerSeats();

    /** Dynamic seat generated when a player clicks near a seat spot (original data slots 3/4). */
    public static class SeatDummyEntity extends Entity {
        protected static final EntityDataAccessor<Integer> TRAIN_ID =
                SynchedEntityData.defineId(SeatDummyEntity.class, EntityDataSerializers.INT);
        protected static final EntityDataAccessor<Integer> SEAT_INDEX =
                SynchedEntityData.defineId(SeatDummyEntity.class, EntityDataSerializers.INT);

        public EntityRailCarRidable train;

        public SeatDummyEntity(EntityType<? extends SeatDummyEntity> type, Level level) {
            super(type, level);
            this.setNoGravity(true);
        }

        public SeatDummyEntity(Level level) {
            this(TrainRegistration.SEAT_DUMMY.get(), level);
        }

        public SeatDummyEntity(Level level, EntityRailCarRidable train, int index) {
            this(TrainRegistration.SEAT_DUMMY.get(), level);
            this.train = train;
            if (train != null) this.entityData.set(TRAIN_ID, train.getId());
            this.entityData.set(SEAT_INDEX, index);
        }

        public int trainId() { return this.entityData.get(TRAIN_ID); }
        public int seatIndex() { return this.entityData.get(SEAT_INDEX); }

        @Override protected void defineSynchedData() {
            this.entityData.define(TRAIN_ID, 0);
            this.entityData.define(SEAT_INDEX, 0);
        }

        @Override protected void addAdditionalSaveData(CompoundTag tag) { }
        @Override protected void readAdditionalSaveData(CompoundTag tag) { this.discard(); }
        @Override public boolean isPickable() { return !isRemoved(); }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide && (train == null || train.isRemoved())) this.discard();
        }

        @Override
        protected void positionRider(Entity passenger, MoveFunction moveFunction) {
            if (train == null) {
                Entity entity = level().getEntity(this.entityData.get(TRAIN_ID));
                if (entity instanceof EntityRailCarRidable ridable) train = ridable;
            }
            if (train == null) {
                moveFunction.accept(passenger, getX(), getY() + 1.0D, getZ());
                return;
            }
            int index = this.entityData.get(SEAT_INDEX);
            RailVec3 rot = train.getPassengerSeats()[index];
            rot.rotateAroundX((float) (train.getXRot() * Math.PI / 180.0D));
            rot.rotateAroundY((float) (-train.getYRot() * Math.PI / 180.0D));
            moveFunction.accept(passenger, train.renderX + rot.x, train.renderY + rot.y, train.renderZ + rot.z);
        }
    }
}
