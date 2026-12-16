package com.hbm.port.machine.turret;

import com.hbm.port.api.energy.BatterySlots;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.turret.TileEntityTurretRadarCommandBase}: the base of Howard
 * (and the wrecked Howard) that accepts radar-designated entities or positions. The update order,
 * the radar-designated flag and the range exemption of {@code entityInLOS} are the original ones.
 */
public abstract class TurretRadarCommandEntity extends TurretEntity implements RadarCommandReceiver {
    /** {@code TileEntityTurretRadarCommandBase.radarDesignatedTarget}. */
    public boolean radarDesignatedTarget = false;

    protected TurretRadarCommandEntity(BlockEntityType<?> type, net.minecraft.core.BlockPos pos,
            BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        if (this.target != null || !this.isOn) return false;
        if (target == null || !target.isAlive()) return false;

        this.radarDesignatedTarget = true;
        if (!this.entityAcceptableTarget(target) || !this.entityInLOS(target)) return false;

        Vec3 pos = this.getTurretPos();
        Vec3 ent = this.getEntityPos(target);
        double dist = pos.distanceTo(ent);

        if (dist > this.getDecetorRange() * 4D) {
            this.turnTowards(ent);
            return true;
        }

        this.target = target;
        return true;
    }

    @Override
    public boolean sendCommandPosition(int x, int y, int z) {
        if (!this.isOn) return false;
        this.turnTowards(new Vec3(x, y, z));
        return true;
    }

    /** {@code TileEntityTurretRadarCommandBase.updateEntity}, server half. */
    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        this.aligned = false;

        if (this.target != null && !this.target.isAlive()) {
            this.target = null;
            this.radarDesignatedTarget = false;
            this.stattrak++;
        }

        if (this.target != null && !this.entityInLOS(this.target)) {
            this.target = null;
            this.radarDesignatedTarget = false;
        }

        this.tPos = this.target == null ? null : this.getEntityPos(this.target);

        if (this.isOn() && this.hasPower()) {
            if (this.tPos != null) this.alignTurret();
        } else {
            this.target = null;
            this.tPos = null;
        }

        if (this.target != null && !this.target.isAlive()) {
            this.target = null;
            this.tPos = null;
            this.radarDesignatedTarget = false;
            this.stattrak++;
        }

        if (this.isOn() && this.hasPower()) {
            this.searchTimer--;
            this.setPower(this.getPower() - this.getConsumption());
            if (this.searchTimer <= 0) {
                this.searchTimer = this.getDecetorInterval();
                if (this.target == null) this.seekNewTarget();
            }
        } else {
            this.searchTimer = 0;
        }

        if (this.aligned) this.updateFiringTick();

        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power,
                this.getMaxPower());
        this.syncRenderState();

        if (this.usesCasings() && this.casingDelay() > 0) {
            if (this.casingDelay > 0) this.casingDelay--;
            else this.spawnCasing();
        }
        this.setChanged();
    }

    /** {@code TileEntityTurretRadarCommandBase.entityInLOS}: radar-designated targets ignore range. */
    @Override
    public boolean entityInLOS(Entity e) {
        if (e.isRemoved() || !e.isAlive()) return false;
        if (!this.hasThermalVision() && e instanceof LivingEntity living
                && living.hasEffect(MobEffects.INVISIBILITY)) return false;

        Vec3 pos = this.getTurretPos();
        Vec3 ent = this.getEntityPos(e);
        Vec3 delta = ent.subtract(pos);
        double length = delta.length();
        if (length < this.getDecetorGrace()
                || (!this.radarDesignatedTarget && length > this.getDecetorRange() * 1.1D)) {
            return false;
        }

        double pitchDeg = Math.toDegrees(Math.asin(delta.normalize().y));
        if (pitchDeg < -this.getTurretDepression() || pitchDeg > this.getTurretElevation()) {
            return false;
        }

        return !this.isObstructed(ent, pos);
    }
}
