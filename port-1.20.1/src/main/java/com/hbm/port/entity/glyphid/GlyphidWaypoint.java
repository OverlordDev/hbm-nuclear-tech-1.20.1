package com.hbm.port.entity.glyphid;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.entity.logic.EntityWaypoint}: the invisible task carrier the glyphid
 * hive system walks to.
 *
 * <p>Registry id {@code hbm:entity_waypoint}, tracking range 250, no spawn egg, exactly like
 * {@code EntityMappings.addEntity(EntityWaypoint.class, "entity_waypoint", 250, false)}.</p>
 *
 * <p>Substitutions: the original checks {@code EntityGlyphidNuclear} among the exceptions, and
 * Big Man Johnson is now part of the hive stage, so the nuclear check is restored; the debug
 * particle tower ({@code MainRegistry.proxy.effectNT}, gated behind
 * {@code MobConfig.waypointDebug}) is not ported because that particle system does not
 * exist.</p>
 */
public class GlyphidWaypoint extends Entity {
    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(GlyphidWaypoint.class, EntityDataSerializers.INT);

    public int maxAge = 2_400;
    public int radius = 3;
    public boolean highPriority;
    protected GlyphidWaypoint additional;
    private boolean hasSpawned;

    public GlyphidWaypoint(EntityType<? extends GlyphidWaypoint> type, Level level) {
        super(type, level);
        this.fireImmune();
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, 0);
    }

    public int getWaypointType() {
        return this.entityData.get(DATA_TYPE);
    }

    public void setWaypointType(int waypointType) {
        this.entityData.set(DATA_TYPE, waypointType);
    }

    public void setHighPriority() {
        this.highPriority = true;
    }

    public void setAdditionalWaypoint(GlyphidWaypoint waypoint) {
        this.additional = waypoint;
    }

    /** {@code EntityWaypoint.getColor} for the (unported) debug particles. */
    public int getColor() {
        return switch (getWaypointType()) {
            case EntityGlyphid.TASK_RETREAT_FOR_REINFORCEMENTS -> 0x5FA6E8;
            case EntityGlyphid.TASK_BUILD_HIVE, EntityGlyphid.TASK_INITIATE_RETREAT -> 0x127766;
            default -> 0x566573;
        };
    }

    @Override
    public void tick() {
        if (this.tickCount >= this.maxAge) {
            this.discard();
            return;
        }
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount % 40 != 0) return;

        AABB box = new AABB(getX(), getY(), getZ(), getX(), getY(), getZ()).inflate(this.radius);
        List<EntityGlyphid> bugs = this.level().getEntitiesOfClass(EntityGlyphid.class, box);
        for (EntityGlyphid bug : bugs) {
            if (this.additional != null && !this.hasSpawned) {
                this.level().addFreshEntity(this.additional);
                this.hasSpawned = true;
            }
            boolean exceptions = bug.getWaypoint() != this || bug instanceof EntityGlyphidScout
                    || bug instanceof EntityGlyphidNuclear;
            if (!exceptions) bug.setCurrentTask(getWaypointType(), this.additional);
            if (getWaypointType() != EntityGlyphid.TASK_BUILD_HIVE || bug instanceof EntityGlyphidScout) {
                this.discard();
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("type", getWaypointType());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setWaypointType(tag.getInt("type"));
    }
}
