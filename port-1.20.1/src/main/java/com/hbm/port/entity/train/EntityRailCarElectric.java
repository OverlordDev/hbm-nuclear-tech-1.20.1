package com.hbm.port.entity.train;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.battery.BatteryRegistration;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityRailCarElectric}: battery-charged rail car (original data slot 3).
 * The original quirks are kept: {@code canAccelerate} always returns true and
 * {@code consumeFuel} does nothing, so stored power charges but is never drained.
 */
public abstract class EntityRailCarElectric extends EntityRailCarRidable {
    /** Original data watcher slot 3. */
    protected static final EntityDataAccessor<Integer> POWER =
            SynchedEntityData.defineId(EntityRailCarElectric.class, EntityDataSerializers.INT);

    protected EntityRailCarElectric(EntityType<? extends EntityRailCarElectric> type, Level level) {
        super(type, level);
    }

    public abstract int getMaxPower();
    public abstract int getPowerConsumption();

    public boolean hasChargeSlot() { return false; }
    public int getChargeSlot() { return 0; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(POWER, 0);
    }

    @Override public boolean canAccelerate() { return true; }
    @Override public void consumeFuel() { }

    public void setPower(int power) { this.entityData.set(POWER, power); }
    public int getPower() { return this.entityData.get(POWER); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (hasChargeSlot()) {
            ItemStack stack = getItem(getChargeSlot());
            if (!stack.isEmpty() && stack.getItem() instanceof IBatteryItem battery) {
                int powerNeeded = getMaxPower() - getPower();
                long powerProvided = Math.min(battery.getDischargeRate(stack), battery.getCharge(stack));
                int powerTransferred = (int) Math.min(powerNeeded, powerProvided);
                if (powerTransferred > 0) {
                    battery.dischargeBattery(stack, powerTransferred);
                    setPower(getPower() + powerTransferred);
                }
            } else if (!stack.isEmpty()) {
                if (stack.is(BatteryRegistration.BATTERY_CREATIVE.get())) setPower(getMaxPower());
            }
        }
    }
}
