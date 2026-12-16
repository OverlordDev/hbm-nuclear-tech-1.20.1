package com.hbm.port.machine.turret;

import com.hbm.port.machine.turret.Turret2Ammo.Pod;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityArtilleryRocket}: the guided 227mm/610mm round of
 * the HIMARS turret.
 *
 * <p>Flight values verbatim: air drag 1.0, gravity 0 while steering and 0.01 once steering is
 * disabled, spawn speed 25 along the barrel, steering
 * {@code RocketSteeringBallisticArc.adjustCourse(rocket, 10D, 15D)} and
 * {@code RocketTargetingPredictive.recalculateTargetPosition}. Health 100, size 0.5. The steering
 * hand-off is the original one: as soon as the remaining distance to the target is within
 * {@code momentum * 1.5} the steering is dropped and the velocity becomes
 * {@code normalize(delta) * momentum}.</p>
 *
 * <p>The chunk ticket is ported with {@code ServerLevel.setChunkForced}; not ported: the client
 * interpolation and the {@code exKerosene} render trail. The impact lambdas are the
 * {@code ItemAmmoHIMARS} ones, reduced exactly like the artillery shells (see
 * {@link Turret2Impacts}).</p>
 */
public class ArtilleryRocketEntity extends Projectile {
    /** {@code TileEntityTurretHIMARS.spawnShell}: {@code setThrowableHeading(..., 25F, 0F)}. */
    public static final float SPAWN_SPEED = 25F;
    /** {@code RocketSteeringBallisticArc.adjustCourse(rocket, 10D, 15D)}. */
    public static final double STEER_SPEED = 10D;
    public static final double STEER_MAX_TURN = 15D;
    /** {@code RocketSteeringBallisticArc.turnSpeed}. */
    public static final double STEER_TURN_SPEED = 45D;
    /** {@code EntityArtilleryRocket.health}. */
    public static final int HEALTH = 100;
    /** {@code EntityArtilleryRocket.getGravityVelocity()} after the steering is disabled. */
    public static final double IDLE_GRAVITY = 0.01D;
    /** Port-only guard for a rocket that never reaches its target. */
    public static final int MAX_AGE = 12_000;

    private int type;
    @Nullable private Entity targetEntity;
    @Nullable private Vec3 lastTargetPos;
    private boolean steering = true;
    private final double[][] targetMotion = new double[20][3];
    public int health = HEALTH;
    @Nullable private ChunkPos forcedChunk;

    public ArtilleryRocketEntity(EntityType<? extends ArtilleryRocketEntity> type, Level level) {
        super(type, level);
    }

    public ArtilleryRocketEntity(Level level) {
        this(Turret2Registration.ARTILLERY_ROCKET.get(), level);
    }

    public ArtilleryRocketEntity setType(int type) {
        this.type = type;
        return this;
    }

    public int getTypeId() { return this.type; }

    @Nullable public Pod getPodType() { return Turret2Ammo.podById(this.type); }

    public ArtilleryRocketEntity setTarget(Entity target) {
        this.targetEntity = target;
        return setTarget(target.getX(), target.getY() - target.getMyRidingOffset()
                + target.getBbHeight() / 2D, target.getZ());
    }

    public ArtilleryRocketEntity setTarget(double x, double y, double z) {
        this.lastTargetPos = new Vec3(x, y, z);
        return this;
    }

    @Nullable public Vec3 getLastTarget() { return this.lastTargetPos; }
    @Nullable public Entity getTargetEntity() { return this.targetEntity; }
    public boolean isSteering() { return this.steering; }

    /** {@code EntityThrowableNT.setThrowableHeading} with the turret's 25F spawn speed. */
    public void setThrowableHeading(double dx, double dy, double dz, float velocity,
            float inaccuracy) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= length;
        dy /= length;
        dz /= length;
        dx += this.random.nextGaussian() * 0.0075D * inaccuracy;
        dy += this.random.nextGaussian() * 0.0075D * inaccuracy;
        dz += this.random.nextGaussian() * 0.0075D * inaccuracy;
        this.setDeltaMovement(dx * velocity, dy * velocity, dz * velocity);
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        this.setYRot((float) (Math.atan2(dx, dz) * 180.0D / Math.PI));
        this.setXRot((float) (Math.atan2(dy, horizontal) * 180.0D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData() { }

    /** {@code EntityArtilleryRocket.loadNeighboringChunks}: single ticket chunk via setChunkForced. */
    public void loadNeighboringChunks(int newChunkX, int newChunkZ) {
        if (!(this.level() instanceof ServerLevel server)) return;
        if (this.forcedChunk != null && this.forcedChunk.x == newChunkX
                && this.forcedChunk.z == newChunkZ) return;
        if (this.forcedChunk != null) {
            server.setChunkForced(this.forcedChunk.x, this.forcedChunk.z, false);
        }
        server.setChunkForced(newChunkX, newChunkZ, true);
        this.forcedChunk = new ChunkPos(newChunkX, newChunkZ);
    }

    /** {@code EntityArtilleryRocket.clearChunkLoader}. */
    public void clearChunkLoader() {
        if (this.forcedChunk != null && this.level() instanceof ServerLevel server) {
            server.setChunkForced(this.forcedChunk.x, this.forcedChunk.z, false);
        }
        this.forcedChunk = null;
    }

    public void killAndClear() {
        this.discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearChunkLoader();
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.lastTargetPos == null) {
            this.discard();
            return;
        }
        this.loadNeighboringChunks((int) Math.floor(this.getX() / 16D),
                (int) Math.floor(this.getZ() / 16D));

        Pod pod = this.getPodType();
        if (pod == null) {
            this.discard();
            return;
        }

        Vec3 delta = this.lastTargetPos.subtract(this.position());
        double momentum = this.getDeltaMovement().length();
        if (delta.length() <= momentum * 1.5D) {
            this.disableSteering(delta, momentum);
        } else {
            if (this.targetEntity != null) this.recalculateTargetPosition(this.targetEntity);
            if (this.steering) this.adjustCourse();
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);
        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 reach = blockHit == null ? to : blockHit.getLocation();

        Entity hit = findEntity(from, reach);
        if (hit != null) {
            Optional<Vec3> intercept = hit.getBoundingBox().inflate(0.3D).clip(from, reach);
            if (intercept.isPresent()) {
                this.setPos(intercept.get());
                this.impact(intercept.get());
                return;
            }
        }
        if (blockHit != null) {
            this.setPos(blockHit.getLocation());
            this.impact(blockHit.getLocation());
            return;
        }

        this.setPos(to);
        if (!this.steering) {
            this.setDeltaMovement(motion.x, motion.y - IDLE_GRAVITY, motion.z);
            this.applyFlightRotation();
        }
    }

    /** {@code EntityArtilleryRocket.disableSteering}. */
    private void disableSteering(Vec3 delta, double momentum) {
        if (!this.steering) return;
        this.steering = false;
        Vec3 direction = delta.normalize();
        this.setDeltaMovement(direction.scale(momentum));
    }

    /** {@code RocketSteeringBallisticArc.adjustCourse}. */
    private void adjustCourse() {
        Vec3 direction = this.getDeltaMovement().normalize();
        double horizontalMomentum = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        Vec3 targetPos = this.lastTargetPos;
        if (targetPos == null || horizontalMomentum <= 0D) return;
        double deltaX = targetPos.x - this.getX();
        double deltaZ = targetPos.z - this.getZ();
        double horizontalDelta = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        double stepsRequired = horizontalDelta / horizontalMomentum;

        double rocketYaw = yaw(direction);
        double rocketPitch = pitch(direction);
        Vec3 target = targetPos.subtract(this.position()).normalize();
        double targetYaw = yaw(target);
        double targetPitch = pitch(target);

        double turnSpeed = Math.min(STEER_MAX_TURN, STEER_TURN_SPEED / Math.max(stepsRequired, 1.0E-9D));
        if (stepsRequired <= 1D) turnSpeed = 180D;

        double deltaYaw = ((targetYaw - rocketYaw) + 180D) % 360D - 180D;
        double deltaPitch = ((targetPitch - rocketPitch) + 180D) % 360D - 180D;

        double turnYaw = Math.min(Math.abs(deltaYaw), turnSpeed) * Math.signum(deltaYaw);
        double turnPitch = Math.min(Math.abs(deltaPitch), turnSpeed) * Math.signum(deltaPitch);

        Vec3 velocity = new Vec3(STEER_SPEED, 0D, 0D)
                .zRot((float) -Math.toRadians(rocketPitch + turnPitch))
                .yRot((float) Math.toRadians(rocketYaw + turnYaw + 90D));
        this.setDeltaMovement(velocity);
    }

    private static double yaw(Vec3 vec) {
        boolean positive = vec.z >= 0D;
        return Math.toDegrees(Math.atan(vec.x / vec.z)) + (positive ? 180D : 0D);
    }

    private static double pitch(Vec3 vec) {
        return Math.toDegrees(Math.atan(vec.y / Math.sqrt(vec.x * vec.x + vec.z * vec.z)));
    }

    /** {@code RocketTargetingPredictive.recalculateTargetPosition}. */
    private void recalculateTargetPosition(Entity target) {
        Vec3 speed = this.getDeltaMovement();
        Vec3 delta = new Vec3(target.getX() - this.getX(), target.getY() - this.getY(),
                target.getZ() - this.getZ());
        double eta = delta.length() - speed.length();

        double motionX = target.getDeltaMovement().x;
        double motionY = target.getDeltaMovement().y;
        double motionZ = target.getDeltaMovement().z;
        for (int i = 1; i < 20; i++) {
            this.targetMotion[i - 1] = this.targetMotion[i];
            motionX += this.targetMotion[i][0];
            motionY += this.targetMotion[i][1];
            motionZ += this.targetMotion[i][2];
        }
        this.targetMotion[19][0] = target.getDeltaMovement().x;
        this.targetMotion[19][1] = target.getDeltaMovement().y;
        this.targetMotion[19][2] = target.getDeltaMovement().z;

        if (eta <= 1D) {
            this.setTarget(target.getX(), target.getY() - target.getMyRidingOffset()
                    + target.getBbHeight() * 0.5D, target.getZ());
            return;
        }
        this.setTarget(target.getX() + (motionX / 20D) * eta,
                target.getY() - target.getMyRidingOffset() + target.getBbHeight() * 0.5D
                        + (motionY / 20D) * eta,
                target.getZ() + (motionZ / 20D) * eta);
    }

    @Nullable
    private Entity findEntity(Vec3 from, Vec3 to) {
        AABB box = this.getBoundingBox().expandTowards(to.subtract(from)).inflate(1D);
        List<Entity> candidates = this.level().getEntities(this, box,
                entity -> entity.isAlive() && entity.isPickable() && !entity.isSpectator());
        Entity nearest = null;
        double nearestDistance = 0D;
        for (Entity candidate : candidates) {
            Optional<Vec3> intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, to);
            if (intercept.isEmpty()) continue;
            double distance = from.distanceToSqr(intercept.get());
            if (distance < nearestDistance || nearestDistance == 0D) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /** {@code EntityArtilleryRocket.onImpact} with the {@code ItemAmmoHIMARS} lambdas. */
    private void impact(Vec3 at) {
        Pod pod = this.getPodType();
        if (pod == null) {
            this.discard();
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        Vec3 direction = motion.lengthSqr() > 1.0E-12D ? motion.normalize() : Vec3.ZERO;
        double x = at.x - direction.x;
        double y = at.y - direction.y;
        double z = at.z - direction.z;
        switch (pod.impact) {
            case MINI_NUKE -> Turret2Impacts.miniNuke(this.level(), x, y, z);
            case PHOSPHORUS -> Turret2Impacts.phosphorus(this.level(), x, y, z, at.x, at.y, at.z,
                    pod.size, pod.rangeMod, 20, 30D, this);
            case NUKE -> Turret2Impacts.nuke(this.level(), at.x, at.y, at.z);
            default -> Turret2Impacts.standard(this.level(), x, y, z, pod.size, pod.rangeMod,
                    pod.breaksBlocks);
        }
        Turret2Impacts.mushroom(this.level(), at.x, at.y, at.z, pod.mushroom);
        this.discard();
    }

    private void applyFlightRotation() {
        Vec3 motion = this.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        float yaw = (float) (Math.atan2(motion.x, motion.z) * 180.0D / Math.PI);
        float pitch = (float) (Math.atan2(motion.y, horizontal) * 180.0D / Math.PI);
        while (pitch - this.xRotO < -180F) this.xRotO -= 360F;
        while (pitch - this.xRotO >= 180F) this.xRotO += 360F;
        while (yaw - this.yRotO < -180F) this.yRotO -= 360F;
        while (yaw - this.yRotO >= 180F) this.yRotO += 360F;
        this.setXRot(this.xRotO + (pitch - this.xRotO) * 0.2F);
        this.setYRot(this.yRotO + (yaw - this.yRotO) * 0.2F);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        if (!this.level().isClientSide && this.health > 0) {
            this.health -= (int) amount;
            if (this.health <= 0) this.discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("type", this.type);
        tag.putBoolean("steering", this.steering);
        if (this.lastTargetPos == null) this.lastTargetPos = this.position();
        tag.putDouble("targetX", this.lastTargetPos.x);
        tag.putDouble("targetY", this.lastTargetPos.y);
        tag.putDouble("targetZ", this.lastTargetPos.z);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.type = tag.getInt("type");
        this.steering = tag.getBoolean("steering");
        this.lastTargetPos = new Vec3(tag.getDouble("targetX"), tag.getDouble("targetY"),
                tag.getDouble("targetZ"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    public static EntityType<ArtilleryRocketEntity> createType() {
        return EntityType.Builder.<ArtilleryRocketEntity>of(ArtilleryRocketEntity::new,
                MobCategory.MISC)
                .sized(0.5F, 0.5F)
                .fireImmune()
                .clientTrackingRange(10)
                .updateInterval(1)
                .build("entity_artillery_rocket");
    }
}
