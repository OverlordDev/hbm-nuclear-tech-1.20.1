package com.hbm.port.entity.mob2;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityUFOBase}: the shared flying-saucer targeting and
 * steering base of {@code EntityFBIDrone}. Synced waypoint X/Y/Z live under the renamed
 * accessors {@code waypointX/Y/Z} because 1.20.1 {@code Entity.getX()} is final.
 */
public abstract class EntityUFOBase extends FlyingMob implements Enemy {
    private static final EntityDataAccessor<Integer> DATA_WAYPOINT_X =
            SynchedEntityData.defineId(EntityUFOBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WAYPOINT_Y =
            SynchedEntityData.defineId(EntityUFOBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WAYPOINT_Z =
            SynchedEntityData.defineId(EntityUFOBase.class, EntityDataSerializers.INT);

    protected int scanCooldown;
    protected int courseChangeCooldown;
    protected Entity target;

    protected EntityUFOBase(EntityType<? extends EntityUFOBase> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_WAYPOINT_X, 0);
        this.entityData.define(DATA_WAYPOINT_Y, 0);
        this.entityData.define(DATA_WAYPOINT_Z, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("wpX", waypointX());
        tag.putInt("wpY", waypointY());
        tag.putInt("wpZ", waypointZ());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("wpX")) setWaypoint(tag.getInt("wpX"), tag.getInt("wpY"), tag.getInt("wpZ"));
    }

    @Override
    public void travel(Vec3 input) {
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        updateEntityActionState();
    }

    /** The original {@code updateEntityActionState}; subclasses call super and continue. */
    protected void updateEntityActionState() {
        if (!this.level().isClientSide()) {
            if (this.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
                this.discard();
                return;
            }
        }
        this.setDeltaMovement(Vec3.ZERO);
        if (this.target != null && !this.target.isAlive()) this.target = null;
        scanForTarget();
        if (this.courseChangeCooldown <= 0) setCourse();
    }

    protected void scanForTarget() {
        int range = getScanRange();
        if (this.scanCooldown <= 0) {
            List<Entity> entities = this.level().getEntities(this,
                    this.getBoundingBox().inflate(range, range / 2.0D, range));
            this.target = null;
            for (Entity entity : entities) {
                if (!entity.isAlive() || !canAttackClass(entity.getClass())) continue;
                if (entity instanceof Player player) {
                    if (player.getAbilities().instabuild) continue;
                    if (player.hasEffect(MobEffects.INVISIBILITY)) continue;
                    if (this.target == null || this.distanceToSqr(entity) < this.distanceToSqr(this.target)) {
                        this.target = entity;
                    }
                }
            }
            this.scanCooldown = getScanDelay();
        }
    }

    protected boolean canAttackClass(Class<?> clazz) {
        return clazz != Entity.class;
    }

    protected int getScanRange() {
        return 50;
    }

    protected int getScanDelay() {
        return 100;
    }

    protected boolean isCourseTraversable(double x, double y, double z, double length) {
        double dx = (x - this.getX()) / length;
        double dy = (y - this.getY()) / length;
        double dz = (z - this.getZ()) / length;
        AABB box = this.getBoundingBox();
        for (int i = 1; i < length; i++) {
            box = box.move(dx, dy, dz);
            if (this.level().getBlockCollisions(this, box).iterator().hasNext()) return false;
        }
        return true;
    }

    protected void approachPosition(double speed) {
        double dx = waypointX() - this.getX();
        double dy = waypointY() - this.getY();
        double dz = waypointZ() - this.getZ();
        Vec3 delta = new Vec3(dx, dy, dz);
        double len = delta.length();
        if (len > 5.0D) {
            if (isCourseTraversable(waypointX(), waypointY(), waypointZ(), len)) {
                this.setDeltaMovement(delta.scale(speed / len));
            } else {
                this.courseChangeCooldown = 0;
            }
        }
    }

    protected void setCourse() {
        if (this.target != null) {
            setCourseForTarget();
            this.courseChangeCooldown = 20 + this.random.nextInt(20);
        } else {
            setCourseWithoutTarget();
            this.courseChangeCooldown = 60 + this.random.nextInt(20);
        }
    }

    protected void setCourseForTarget() {
        Vec3 vec = new Vec3(this.getX() - this.target.getX(), 0.0D, this.getZ() - this.target.getZ());
        vec = vec.yRot((float) (Math.PI * 2.0D * this.random.nextDouble()));
        double length = vec.length();
        if (length < 1.0E-4D) length = 1.0D;
        double overshoot = 10.0D + this.random.nextDouble() * 10.0D;
        int wx = Mth.floor(this.target.getX() - vec.x / length * overshoot);
        int wz = Mth.floor(this.target.getZ() - vec.z / length * overshoot);
        int wy = Math.max(heightAt(wx, wz), Mth.floor(this.target.getY())) + targetHeightOffset();
        setWaypoint(wx, wy, wz);
    }

    protected int targetHeightOffset() {
        return 2 + this.random.nextInt(2);
    }

    protected int wanderHeightOffset() {
        return 2 + this.random.nextInt(3);
    }

    protected int heightAt(int x, int z) {
        return this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    protected void setCourseWithoutTarget() {
        int x = Mth.floor(this.getX() + this.random.nextGaussian() * 5.0D);
        int z = Mth.floor(this.getZ() + this.random.nextGaussian() * 5.0D);
        setWaypoint(x, heightAt(x, z) + wanderHeightOffset(), z);
    }

    public void setWaypoint(int x, int y, int z) {
        this.entityData.set(DATA_WAYPOINT_X, x);
        this.entityData.set(DATA_WAYPOINT_Y, y);
        this.entityData.set(DATA_WAYPOINT_Z, z);
    }

    public int waypointX() {
        return this.entityData.get(DATA_WAYPOINT_X);
    }

    public int waypointY() {
        return this.entityData.get(DATA_WAYPOINT_Y);
    }

    public int waypointZ() {
        return this.entityData.get(DATA_WAYPOINT_Z);
    }
}
