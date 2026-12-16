package com.hbm.port.entity.train;

import com.hbm.port.block.rails.IRailNTM.MoveContext;
import com.hbm.port.block.rails.IRailNTM.RailCheckType;
import com.hbm.port.block.rails.IRailNTM.RailContext;
import com.hbm.port.block.rails.IRailNTM.TrackGauge;
import com.hbm.port.block.rails.IRailNTM;
import com.hbm.port.block.rails.RailVec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.train.EntityRailCarBase}: the shared rail-car logic.
 * Movement along the ported {@link IRailNTM} tracks, the logical train unit (LTU) that
 * couples cars, coupling-point lookup, and the invisible bounding-box dummy entities.
 *
 * <p>1.20.1 differences: the client {@code setPositionAndRotation2} interpolation and the
 * motion-field yaw/pitch sync hack are replaced by entity tracking (server setRenderPos
 * writes the real rotation); {@code ILookOverlay} does not exist in the port. Server tick
 * behaviour, the {@code getRelPosAlongRail} walk (including its flip quirk), LTU speed
 * summing, approach movement, smart-suspension wagon combining and collision push force
 * are the original formulas.</p>
 */
public abstract class EntityRailCarBase extends Entity {
    public LogicalTrainUnit ltu;
    public int ltuIndex = 0;
    public boolean isOnRail = true;
    private int turnProgress;
    private double trainX;
    private double trainY;
    private double trainZ;
    private double trainYaw;
    private double trainPitch;
    private float movementYaw;
    private float movementPitch;
    public double lastRenderX;
    public double lastRenderY;
    public double lastRenderZ;
    public double renderX;
    public double renderY;
    public double renderZ;
    public double cachedSpeed;

    public EntityRailCarBase coupledFront;
    public EntityRailCarBase coupledBack;

    public boolean initDummies = false;
    public BoundingBoxDummyEntity[] dummies = new BoundingBoxDummyEntity[0];

    protected EntityRailCarBase(EntityType<? extends EntityRailCarBase> type, Level level) {
        super(type, level);
    }

    public abstract double getCurrentSpeed();
    public abstract double getMaxRailSpeed();
    public abstract TrackGauge getGauge();
    public abstract double getLengthSpan();
    public abstract double getCollisionSpan();

    /** Block the train currently wants to snap to (original: posY + 0.25). */
    public BlockPos getCurrentAnchorPos() {
        return BlockPos.containing(getX(), getY() + 0.25D, getZ());
    }

    public void derail() {
        isOnRail = false;
    }

    /** Original {@code interactFirst} coupling branch (coupling tool, server authoritative). */
    protected boolean tryCouple(Player player, InteractionHand hand) {
        if (level().isClientSide) return false;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(TrainRegistration.COUPLING_TOOL.get())) return false;
        List<EntityRailCarBase> intersecting = level().getEntitiesOfClass(EntityRailCarBase.class,
                getBoundingBox().inflate(2.0D, 0.0D, 2.0D));
        for (EntityRailCarBase neighbor : intersecting) {
            if (neighbor == this) continue;
            if (neighbor.getGauge() != getGauge()) continue;
            TrainCoupling closestOwn = null;
            TrainCoupling closestNeighbor = null;
            double closestDist = Double.POSITIVE_INFINITY;
            for (TrainCoupling own : TrainCoupling.values()) {
                for (TrainCoupling other : TrainCoupling.values()) {
                    RailVec3 ownPos = getCouplingPos(own);
                    RailVec3 neighborPos = neighbor.getCouplingPos(other);
                    if (ownPos != null && neighborPos != null) {
                        double dx = ownPos.x - neighborPos.x;
                        double dy = ownPos.y - neighborPos.y;
                        double dz = ownPos.z - neighborPos.z;
                        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (length < 1.0D && length < closestDist) {
                            closestDist = length;
                            closestOwn = own;
                            closestNeighbor = other;
                        }
                    }
                }
            }
            if (closestOwn != null && closestNeighbor != null) {
                if (getCoupledTo(closestOwn) != null) continue;
                if (neighbor.getCoupledTo(closestNeighbor) != null) continue;
                couple(closestOwn, neighbor);
                neighbor.couple(closestNeighbor, this);
                if (ltu != null) ltu.dissolveTrain();
                if (neighbor.ltu != null) neighbor.ltu.dissolveTrain();
                player.swing(hand);
                player.sendSystemMessage(Component.literal("Coupled " + hashCode() + " (" + closestOwn.name()
                        + ") to " + neighbor.hashCode() + " (" + closestNeighbor.name() + ")"));
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastRenderX = renderX;
            lastRenderY = renderY;
            lastRenderZ = renderZ;
            BlockPos anchor = getCurrentAnchorPos();
            RailVec3 frontPos = getRelPosAlongRail(anchor, getLengthSpan(),
                    new MoveContext(RailCheckType.FRONT, getCollisionSpan() - getLengthSpan()));
            RailVec3 backPos = getRelPosAlongRail(anchor, -getLengthSpan(),
                    new MoveContext(RailCheckType.BACK, getCollisionSpan() - getLengthSpan()));
            if (frontPos != null && backPos != null) {
                renderX = (frontPos.x + backPos.x) / 2.0D;
                renderY = (frontPos.y + backPos.y) / 2.0D;
                renderZ = (frontPos.z + backPos.z) / 2.0D;
            } else {
                renderX = getX();
                renderY = getY();
                renderZ = getZ();
            }
            return;
        }
        if (!isOnRail) {
            if (coupledFront != null) coupledFront.couple(coupledFront.getCouplingFrom(this), null);
            if (coupledBack != null) coupledBack.couple(coupledBack.getCouplingFrom(this), null);
            coupledFront = null;
            coupledBack = null;
        }
        if (coupledFront != null && coupledFront.isRemoved()) {
            coupledFront = null;
            if (ltu != null) ltu.dissolveTrain();
        }
        if (coupledBack != null && coupledBack.isRemoved()) {
            coupledBack = null;
            if (ltu != null) ltu.dissolveTrain();
        }
        if (ltu == null && (coupledFront == null || coupledBack == null) && isOnRail) {
            LogicalTrainUnit.generateTrain(this);
        }
        if (!isOnRail) {
            RailVec3 motion = new RailVec3(0.0D, 0.0D, cachedSpeed);
            motion.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
            move(MoverType.SELF, new Vec3(motion.x, motion.y - 0.04D, motion.z));
            renderX = getX();
            renderY = getY();
            renderZ = getZ();
            cachedSpeed *= 0.95D;
        }
        DummyConfig[] definitions = getDummies();
        if (!initDummies) {
            dummies = new BoundingBoxDummyEntity[definitions.length];
            for (int i = 0; i < definitions.length; i++) {
                DummyConfig def = definitions[i];
                BoundingBoxDummyEntity dummy = new BoundingBoxDummyEntity(level(), this, def.width, def.height);
                RailVec3 rot = new RailVec3(def.offset.x, def.offset.y, def.offset.z);
                rot.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
                dummy.setPos(getX() + rot.x, getY() + rot.y, getZ() + rot.z);
                level().addFreshEntity(dummy);
                dummies[i] = dummy;
            }
            initDummies = true;
        }
        if (renderY != 0.0D) {
            for (int i = 0; i < definitions.length; i++) {
                DummyConfig def = definitions[i];
                BoundingBoxDummyEntity dummy = dummies[i];
                if (dummy == null) continue;
                RailVec3 rot = new RailVec3(def.offset.x, def.offset.y, def.offset.z);
                rot.rotateAroundX((float) (getXRot() * Math.PI / 180.0D));
                rot.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
                dummy.setPos(renderX + rot.x, renderY + rot.y, renderZ + rot.z);
            }
        }
    }

    public RailVec3 getRelPosAlongRail(BlockPos anchor, double distanceToCover, MoveContext context) {
        return getRelPosAlongRail(anchor, distanceToCover, getGauge(), level(),
                new RailVec3(getX(), getY(), getZ()), getYRot(), context);
    }

    /** Original static rail walk; the {@code flip} sign quirk (distance already abs-valued) is kept. */
    public static RailVec3 getRelPosAlongRail(BlockPos anchor, double distanceToCover, TrackGauge gauge,
            Level level, RailVec3 next, float yaw, MoveContext context) {
        if (distanceToCover < 0.0D) {
            distanceToCover *= -1.0D;
            yaw += 180.0F;
        }
        int it = 0;
        do {
            it++;
            if (it > 30) return null;
            int x = anchor.getX();
            int y = anchor.getY();
            int z = anchor.getZ();
            RailVec3 rot = new RailVec3(0.0D, 0.0D, 1.0D);
            rot.rotateAroundY((float) (-yaw * Math.PI / 180.0D));
            if (level.getBlockState(anchor).getBlock() instanceof IRailNTM rail) {
                if (it == 1) {
                    next = rail.getTravelLocation(level, anchor, next.x, next.y, next.z,
                            rot.x, rot.y, rot.z, 0.0D, new RailContext(), context);
                }
                boolean flip = distanceToCover < 0.0D;
                if (rail.getGauge(level, anchor) == gauge) {
                    RailContext info = new RailContext();
                    RailVec3 prev = next;
                    next = rail.getTravelLocation(level, anchor, prev.x, prev.y, prev.z,
                            rot.x, rot.y, rot.z, distanceToCover, info, context);
                    distanceToCover = info.overshoot;
                    anchor = info.pos;
                    yaw = generateYaw(next, prev) * (flip ? -1.0F : 1.0F);
                } else {
                    return null;
                }
            } else {
                return null;
            }
            if (anchor == null) return next;
        } while (distanceToCover != 0.0D);
        return next;
    }

    public static float generateYaw(RailVec3 front, RailVec3 back) {
        double deltaX = front.x - back.x;
        double deltaZ = front.z - back.z;
        double radians = -Math.atan2(deltaX, deltaZ);
        return (float) wrapAngleTo180(radians * 180.0D / Math.PI);
    }

    private static double wrapAngleTo180(double angle) {
        angle %= 360.0D;
        if (angle >= 180.0D) angle -= 360.0D;
        if (angle < -180.0D) angle += 360.0D;
        return angle;
    }

    /** Original world-tick (Phase.END) motion pass: one unified speed per logical train. */
    public static void updateMotion(Level level) {
        if (level.isClientSide) return;
        Set<LogicalTrainUnit> ltus = new HashSet<>();
        if (level instanceof ServerLevel server) {
            for (Entity e : server.getAllEntities()) {
                if (e instanceof EntityRailCarBase train && train.ltu != null) ltus.add(train.ltu);
            }
        }
        for (LogicalTrainUnit ltu : ltus) {
            double speed = ltu.getTotalSpeed() + ltu.pushForce;
            if (Math.abs(speed) < 0.001D) speed = 0.0D;
            for (EntityRailCarBase car : ltu.trains) car.cachedSpeed = speed;
            if (ltu.trains.length == 1) {
                EntityRailCarBase train = ltu.trains[0];
                BlockPos anchor = BlockPos.containing(train.getX(), train.getY(), train.getZ());
                RailVec3 newPos = train.getRelPosAlongRail(anchor, speed, new MoveContext(RailCheckType.CORE, 0.0D));
                if (newPos == null) {
                    train.derail();
                    ltu.dissolveTrain();
                    continue;
                }
                train.setPos(newPos.x, newPos.y, newPos.z);
                anchor = train.getCurrentAnchorPos();
                RailVec3 frontPos = train.getRelPosAlongRail(anchor, train.getLengthSpan(),
                        new MoveContext(RailCheckType.FRONT, train.getCollisionSpan() - train.getLengthSpan()));
                RailVec3 backPos = train.getRelPosAlongRail(anchor, -train.getLengthSpan(),
                        new MoveContext(RailCheckType.BACK, train.getCollisionSpan() - train.getLengthSpan()));
                if (frontPos == null || backPos == null) {
                    train.derail();
                    ltu.dissolveTrain();
                    continue;
                }
                ltu.setRenderPos(train, frontPos, backPos);
                ltu.pushForce = 0.0D;
                ltu.collideTrain(speed);
                continue;
            }
            if (speed == 0.0D) ltu.combineWagons();
            else ltu.moveTrainByApproach(speed);
            ltu.pushForce = 0.0D;
            ltu.collideTrain(speed);
        }
    }

    public DummyConfig[] getDummies() {
        return new DummyConfig[0];
    }

    public static class DummyConfig {
        public RailVec3 offset;
        public float width;
        public float height;

        public DummyConfig(float width, float height, RailVec3 offset) {
            this.width = width;
            this.height = height;
            this.offset = offset;
        }
    }

    public enum TrainCoupling { FRONT, BACK }

    public double getCouplingDist(TrainCoupling coupling) {
        return 0.0D;
    }

    @Nullable
    public RailVec3 getCouplingPos(TrainCoupling coupling) {
        double dist = getCouplingDist(coupling);
        if (dist <= 0.0D) return null;
        if (coupling == TrainCoupling.BACK) dist *= -1.0D;
        RailVec3 rot = new RailVec3(0.0D, 0.0D, dist);
        rot.rotateAroundY((float) (-getYRot() * Math.PI / 180.0D));
        rot.x += renderX;
        rot.y += renderY;
        rot.z += renderZ;
        return rot;
    }

    @Nullable
    public EntityRailCarBase getCoupledTo(TrainCoupling coupling) {
        return coupling == TrainCoupling.FRONT ? coupledFront : coupling == TrainCoupling.BACK ? coupledBack : null;
    }

    @Nullable
    public TrainCoupling getCouplingFrom(EntityRailCarBase coupledTo) {
        return coupledTo == coupledFront ? TrainCoupling.FRONT : coupledTo == coupledBack ? TrainCoupling.BACK : null;
    }

    public void couple(TrainCoupling coupling, EntityRailCarBase to) {
        if (coupling == TrainCoupling.FRONT) coupledFront = to;
        else if (coupling == TrainCoupling.BACK) coupledBack = to;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    /** Invisible entity carrying the train's dynamic bounding structure (original data slots 3/4/5). */
    public static class BoundingBoxDummyEntity extends Entity {
        protected static final EntityDataAccessor<Integer> TRAIN_ID =
                SynchedEntityData.defineId(BoundingBoxDummyEntity.class, EntityDataSerializers.INT);
        protected static final EntityDataAccessor<Float> WIDTH =
                SynchedEntityData.defineId(BoundingBoxDummyEntity.class, EntityDataSerializers.FLOAT);
        protected static final EntityDataAccessor<Float> HEIGHT =
                SynchedEntityData.defineId(BoundingBoxDummyEntity.class, EntityDataSerializers.FLOAT);

        public EntityRailCarBase train;

        public BoundingBoxDummyEntity(EntityType<? extends BoundingBoxDummyEntity> type, Level level) {
            super(type, level);
            this.setNoGravity(true);
        }

        public BoundingBoxDummyEntity(Level level) {
            this(TrainRegistration.BOUNDING_DUMMY.get(), level);
        }

        public BoundingBoxDummyEntity(Level level, EntityRailCarBase train, float width, float height) {
            this(TrainRegistration.BOUNDING_DUMMY.get(), level);
            this.train = train;
            if (train != null) this.entityData.set(TRAIN_ID, train.getId());
            setSize(width, height);
        }

        /** 1.20.1 entity dimensions come from the type (2x1, matching every original definition). */
        public void setSize(float width, float height) {
            this.entityData.set(WIDTH, width);
            this.entityData.set(HEIGHT, height);
        }

        public int trainId() { return this.entityData.get(TRAIN_ID); }
        public float dummyWidth() { return this.entityData.get(WIDTH); }
        public float dummyHeight() { return this.entityData.get(HEIGHT); }

        @Override protected void defineSynchedData() {
            this.entityData.define(TRAIN_ID, 0);
            this.entityData.define(WIDTH, 1.0F);
            this.entityData.define(HEIGHT, 1.0F);
        }

        @Override protected void addAdditionalSaveData(CompoundTag tag) { }
        @Override protected void readAdditionalSaveData(CompoundTag tag) { this.discard(); }
        @Override public boolean isPushable() { return true; }
        @Override public boolean isPickable() { return !isRemoved(); }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (train != null) return train.hurt(source, amount);
            return super.hurt(source, amount);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            if (train != null) return train.interact(player, hand);
            return super.interact(player, hand);
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) {
                if (train == null || train.isRemoved()) this.discard();
            } else {
                setSize(this.entityData.get(WIDTH), this.entityData.get(HEIGHT));
            }
        }
    }

    /** A coupled chain of cars moving with one unified speed (original {@code LogicalTrainUnit}). */
    public static class LogicalTrainUnit {
        protected double pushForce;
        protected EntityRailCarBase[] trains;

        public double pushForce() { return pushForce; }
        public EntityRailCarBase[] trains() { return trains; }

        /** Assumes that the train is an endpoint, i.e. that only one coupling is in use. */
        public static LogicalTrainUnit generateTrain(EntityRailCarBase train) {
            List<EntityRailCarBase> links = new ArrayList<>();
            Set<EntityRailCarBase> brake = new HashSet<>();
            LogicalTrainUnit ltu = new LogicalTrainUnit();
            if (train.coupledFront == null && train.coupledBack == null) {
                ltu.trains = new EntityRailCarBase[] {train};
                train.ltu = ltu;
                train.ltuIndex = 0;
                return ltu;
            }
            EntityRailCarBase current = train;
            EntityRailCarBase next = null;
            do {
                next = null;
                if (current.coupledFront != null && !brake.contains(current.coupledFront)) next = current.coupledFront;
                if (current.coupledBack != null && !brake.contains(current.coupledBack)) next = current.coupledBack;
                links.add(current);
                brake.add(current);
                current = next;
            } while (next != null);
            ltu.trains = new EntityRailCarBase[links.size()];
            for (int i = 0; i < ltu.trains.length; i++) {
                ltu.trains[i] = links.get(i);
                ltu.trains[i].ltu = ltu;
                ltu.trains[i].ltuIndex = i;
            }
            return ltu;
        }

        public void dissolveTrain() {
            if (trains == null) return;
            for (EntityRailCarBase train : trains) {
                train.ltu = null;
                train.ltuIndex = 0;
            }
        }

        /** Moves all wagons toward the chain center until the coupling points roughly touch. */
        public void combineWagons() {
            if (trains == null || trains.length <= 1) return;
            boolean odd = trains.length % 2 == 1;
            int centerIndex = odd ? trains.length / 2 : trains.length / 2 - 1;
            EntityRailCarBase center = trains[centerIndex];
            EntityRailCarBase prev = center;
            for (int i = centerIndex - 1; i >= 0; i--) {
                EntityRailCarBase next = trains[i];
                moveWagonTo(prev, next);
                prev = next;
            }
            prev = center;
            for (int i = centerIndex + 1; i < trains.length; i++) {
                EntityRailCarBase next = trains[i];
                moveWagonTo(prev, next);
                prev = next;
            }
        }

        public void moveWagonTo(EntityRailCarBase moveTo, EntityRailCarBase moving) {
            TrainCoupling prevCouple = moveTo.getCouplingFrom(moving);
            TrainCoupling nextCouple = moving.getCouplingFrom(moveTo);
            RailVec3 prevLoc = moveTo.getCouplingPos(prevCouple);
            RailVec3 nextLoc = moving.getCouplingPos(nextCouple);
            if (prevLoc == null || nextLoc == null) return;
            double dx = prevLoc.x - nextLoc.x;
            double dz = prevLoc.z - nextLoc.z;
            double len = Math.sqrt(dx * dx + dz * dz);
            len = len / (0.5D / (len * len) + 1.0D);
            BlockPos anchor = BlockPos.containing(moving.getX(), moving.getY(), moving.getZ());
            RailVec3 trainPos = new RailVec3(moving.getX(), moving.getY(), moving.getZ());
            float yaw = EntityRailCarBase.generateYaw(prevLoc, nextLoc);
            RailVec3 newPos = EntityRailCarBase.getRelPosAlongRail(anchor, len, moving.getGauge(),
                    moving.level(), trainPos, yaw, new MoveContext(RailCheckType.CORE, 0.0D));
            if (newPos == null) {
                moving.derail();
                dissolveTrain();
                return;
            }
            moving.setPos(newPos.x, newPos.y, newPos.z);
            anchor = moving.getCurrentAnchorPos();
            RailVec3 frontPos = moving.getRelPosAlongRail(anchor, moving.getLengthSpan(),
                    new MoveContext(RailCheckType.FRONT, moving.getCollisionSpan() - moving.getLengthSpan()));
            RailVec3 backPos = moving.getRelPosAlongRail(anchor, -moving.getLengthSpan(),
                    new MoveContext(RailCheckType.BACK, moving.getCollisionSpan() - moving.getLengthSpan()));
            if (frontPos == null || backPos == null) {
                moving.derail();
                dissolveTrain();
            } else {
                setRenderPos(moving, frontPos, backPos);
            }
        }

        /** @deprecated original dead code, kept for completeness. */
        @Deprecated
        public void moveTrain() {
            EntityRailCarBase prev = trains[0];
            TrainCoupling dir = prev.getCouplingFrom(null);
            double totalSpeed = 0.0D;
            double maxSpeed = Double.POSITIVE_INFINITY;
            for (EntityRailCarBase train : trains) {
                boolean con = train.getCouplingFrom(prev) == dir;
                double speed = train.getCurrentSpeed();
                if (!con) speed *= -1.0D;
                totalSpeed += speed;
                maxSpeed = Math.min(maxSpeed, train.getMaxRailSpeed());
                prev = train;
            }
            if (Math.abs(totalSpeed) > maxSpeed) totalSpeed = maxSpeed * Math.signum(totalSpeed);
            moveTrainBy(totalSpeed);
        }

        /** @deprecated original dead code, kept for completeness. */
        @Deprecated
        public void moveTrainBy(double totalSpeed) {
            for (EntityRailCarBase train : trains) {
                BlockPos anchor = train.getCurrentAnchorPos();
                RailVec3 corePos = train.getRelPosAlongRail(anchor, totalSpeed, new MoveContext(RailCheckType.CORE, 0.0D));
                if (corePos == null) {
                    train.derail();
                    dissolveTrain();
                    return;
                }
                train.setPos(corePos.x, corePos.y, corePos.z);
                anchor = train.getCurrentAnchorPos();
                RailVec3 frontPos = train.getRelPosAlongRail(anchor, train.getLengthSpan(), new MoveContext(RailCheckType.FRONT, 0.0D));
                RailVec3 backPos = train.getRelPosAlongRail(anchor, -train.getLengthSpan(), new MoveContext(RailCheckType.BACK, 0.0D));
                if (frontPos == null || backPos == null) {
                    train.derail();
                    dissolveTrain();
                    return;
                }
                setRenderPos(train, frontPos, backPos);
            }
        }

        /** Total speed of the LTU, negative if backwards compared to the arbitrary front wagon. */
        public double getTotalSpeed() {
            EntityRailCarBase prev = trains[0];
            double totalSpeed = 0.0D;
            double maxSpeed = Double.POSITIVE_INFINITY;
            boolean reverseTheReverse = prev.getCouplingFrom(null) == TrainCoupling.BACK;
            if (trains.length == 1) return prev.getCurrentSpeed();
            for (EntityRailCarBase train : trains) {
                boolean reverse = false;
                EntityRailCarBase conFront = train.getCoupledTo(TrainCoupling.FRONT);
                EntityRailCarBase conBack = train.getCoupledTo(TrainCoupling.BACK);
                if (conFront != null && conFront.ltuIndex > train.ltuIndex) reverse = true;
                if (conBack != null && conBack.ltuIndex < train.ltuIndex) reverse = true;
                reverse ^= reverseTheReverse;
                double speed = train.getCurrentSpeed();
                if (reverse) speed *= -1.0D;
                totalSpeed += speed;
                maxSpeed = Math.min(maxSpeed, train.getMaxRailSpeed());
                prev = train;
            }
            if (Math.abs(totalSpeed) > maxSpeed) totalSpeed = maxSpeed * Math.signum(totalSpeed);
            return totalSpeed;
        }

        /** Determines the front wagon from the movement and moves it, then moves all others toward it. */
        public void moveTrainByApproach(double speed) {
            EntityRailCarBase previous = null;
            EntityRailCarBase first = trains[0];
            boolean forward = speed > 0.0D;
            boolean order = forward ^ first.getCouplingFrom(null) == TrainCoupling.BACK;
            for (int i = order ? 0 : trains.length - 1; order ? i < trains.length : i >= 0; i += order ? 1 : -1) {
                EntityRailCarBase current = trains[i];
                if (previous == null) {
                    if (first == current) speed *= -1.0D;
                    boolean inReverse = first.getCouplingFrom(null) == current.getCouplingFrom(null);
                    int sigNum = inReverse ? 1 : -1;
                    BlockPos anchor = current.getCurrentAnchorPos();
                    RailVec3 frontPos = current.getRelPosAlongRail(anchor, (speed + current.getLengthSpan()) * -sigNum,
                            new MoveContext(RailCheckType.FRONT, current.getCollisionSpan() - current.getLengthSpan()));
                    if (frontPos == null) {
                        current.derail();
                        dissolveTrain();
                        return;
                    }
                    anchor = current.getCurrentAnchorPos();
                    RailVec3 corePos = current.getRelPosAlongRail(anchor, speed * -sigNum, new MoveContext(RailCheckType.CORE, 0.0D));
                    if (corePos == null) {
                        current.derail();
                        dissolveTrain();
                        return;
                    }
                    current.setPos(corePos.x, corePos.y, corePos.z);
                    RailVec3 backPos = current.getRelPosAlongRail(anchor, (speed - current.getLengthSpan()) * -sigNum,
                            new MoveContext(RailCheckType.BACK, current.getCollisionSpan() - current.getLengthSpan()));
                    if (backPos == null) {
                        current.derail();
                        dissolveTrain();
                        return;
                    }
                    setRenderPos(current, inReverse ? backPos : frontPos, inReverse ? frontPos : backPos);
                } else {
                    moveWagonTo(previous, current);
                }
                previous = current;
            }
        }

        /** Uses the front and back bogey positions to set render pos and angles of a wagon. */
        public void setRenderPos(EntityRailCarBase current, RailVec3 frontPos, RailVec3 backPos) {
            current.renderX = (frontPos.x + backPos.x) / 2.0D;
            current.renderY = (frontPos.y + backPos.y) / 2.0D;
            current.renderZ = (frontPos.z + backPos.z) / 2.0D;
            current.yRotO = current.getYRot();
            current.setYRot(current.movementYaw = generateYaw(frontPos, backPos));
            double dx = frontPos.x - backPos.x;
            double dy = frontPos.y - backPos.y;
            double dz = frontPos.z - backPos.z;
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            current.setXRot(current.movementPitch = (float) (Math.asin(dy / length) * 180.0D / Math.PI));
        }

        public void collideTrain(double speed) {
            EntityRailCarBase collidingTrain = speed > 0.0D ? trains[0] : trains[trains.length - 1];
            List<EntityRailCarBase> intersect = collidingTrain.level().getEntitiesOfClass(
                    EntityRailCarBase.class, collidingTrain.getBoundingBox().inflate(1.0D, 1.0D, 1.0D));
            EntityRailCarBase collidesWith = null;
            for (EntityRailCarBase train : intersect) {
                if (train.ltu != null && train.ltu != this) {
                    collidesWith = train;
                    break;
                }
            }
            if (collidesWith == null) return;
            double dx = collidingTrain.getX() - collidesWith.getX();
            double dz = collidingTrain.getZ() - collidesWith.getZ();
            double totalSpan = collidingTrain.getCollisionSpan() + collidesWith.getCollisionSpan();
            double diff = Math.sqrt(dx * dx + dz * dz);
            if (diff > totalSpan) return;
            double push = totalSpan - diff;
            EntityRailCarBase[][] whatever = {{collidingTrain, collidesWith}, {collidesWith, collidingTrain}};
            for (EntityRailCarBase[] array : whatever) {
                LogicalTrainUnit ltu = array[0].ltu;
                if (ltu.trains.length == 1) {
                    RailVec3 rot = new RailVec3(0.0D, 0.0D, array[0].getCollisionSpan());
                    rot.rotateAroundX((float) (array[0].getXRot() * Math.PI / 180.0D));
                    rot.rotateAroundY((float) (-array[0].getYRot() * Math.PI / 180.0D));
                    double fdx = array[1].getX() - (array[0].getX() + rot.x);
                    double fdz = array[1].getZ() - (array[0].getZ() + rot.z);
                    double bdx = array[1].getX() - (array[0].getX() - rot.x);
                    double bdz = array[1].getZ() - (array[0].getZ() - rot.z);
                    if (Math.sqrt(fdx * fdx + fdz * fdz) > Math.sqrt(bdx * bdx + bdz * bdz)) ltu.pushForce += push;
                    else ltu.pushForce -= push;
                } else {
                    if (array[0].ltuIndex < ltu.trains.length / 2) ltu.pushForce -= push;
                    else ltu.pushForce += push;
                }
            }
        }
    }
}
