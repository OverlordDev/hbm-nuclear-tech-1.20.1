package com.hbm.port.entity.train;

import com.hbm.port.block.rails.IRailNTM.TrackGauge;
import com.hbm.port.block.rails.RailVec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;

/**
 * Port of {@code TrainCargoTram}: the electric standard-gauge flat-bed tram.
 * Values: size 5x2, acceleration 0.01/tick, passive brake 0.95, powered max 0.5,
 * rail max 1.0, spans 1.5/2.5, coupling 2.75, 29 inventory slots (slot 28 charges),
 * 1000 HE capacity at 10 HE consumption. Destruction discards it with no drops,
 * exactly like the original {@code attackEntityFrom}.
 */
public class TrainCargoTram extends EntityRailCarElectric implements MenuProvider {
    public TrainCargoTram(EntityType<? extends TrainCargoTram> type, Level level) {
        super(type, level);
    }

    public TrainCargoTram(Level level) {
        this(TrainRegistration.CARGO_TRAM.get(), level);
    }

    @Override public double getPoweredAcceleration() { return 0.01D; }
    @Override public double getPassivBrake() { return 0.95D; }
    @Override public boolean shouldUseEngineBrake(Player player) { return Math.abs(engineSpeed) < 0.1D; }
    @Override public double getMaxPoweredSpeed() { return 0.5D; }
    @Override public double getMaxRailSpeed() { return 1.0D; }
    @Override public TrackGauge getGauge() { return TrackGauge.STANDARD; }
    @Override public double getLengthSpan() { return 1.5D; }
    @Override public double getCollisionSpan() { return 2.5D; }
    @Override public RailVec3 getRiderSeatPosition() { return new RailVec3(0.375D, 2.375D, 0.5D); }
    @Override public boolean shouldRiderSit() { return false; }
    @Override public int getContainerSize() { return 29; }

    @Override
    public String getInventoryName() {
        return hasCustomInventoryName() ? getEntityName() : "container.hbm.train_cargo_tram";
    }

    @Override public double getCouplingDist(TrainCoupling coupling) { return coupling != null ? 2.75D : 0.0D; }
    @Override public int getMaxPower() { return getPowerConsumption() * 100; }
    @Override public int getPowerConsumption() { return 10; }
    @Override public boolean hasChargeSlot() { return true; }
    @Override public int getChargeSlot() { return 28; }

    @Override
    public DummyConfig[] getDummies() {
        return new DummyConfig[] {
                new DummyConfig(2.0F, 1.0F, new RailVec3(0.0D, 0.0D, 1.5D)),
                new DummyConfig(2.0F, 1.0F, new RailVec3(0.0D, 0.0D, 0.0D)),
                new DummyConfig(2.0F, 1.0F, new RailVec3(0.0D, 0.0D, -1.5D))
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRemoved()) discard();
        return true;
    }

    @Override
    public RailVec3[] getPassengerSeats() {
        return new RailVec3[] {
                new RailVec3(0.5D, 1.75D, -1.5D),
                new RailVec3(-0.5D, 1.75D, -1.5D)
        };
    }

    @Override
    public Component getDisplayName() {
        return hasCustomInventoryName() ? Component.literal(getEntityName())
                : Component.translatable(getInventoryName());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TrainCargoTramMenu(id, inventory, this);
    }
}
