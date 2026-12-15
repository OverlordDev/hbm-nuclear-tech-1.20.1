package com.hbm.port.machine.converters;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityConverterRfHe} (95): accepts RF (Forge Energy)
 * into a 1,000,000 RF buffer and produces HE for the UNINOS network.
 *
 * <p>Values are the original ones: {@code maxPower = 5,000,000} HE, {@code rfInput = 2},
 * {@code heOutput = 5}, {@code inputDecay = 0.0} and
 * {@code new EnergyStorage(1_000_000, 1_000_000, 1_000_000)}. Every tick the converter consumes
 * {@code min(stored, (maxPower - power) * 2 / 5)} RF and adds
 * {@code rfCreated * 5 / 2} HE with integer arithmetic, so an odd RF amount loses the truncated HE
 * exactly like the original. The buffer can only be filled from outside, never drained by FE
 * consumers, matching the original {@code IEnergyHandler.extractEnergy -> 0}.</p>
 *
 * <p>NBT: {@code power} (long) and the CoFH-style {@code Energy} (int). The config hooks
 * ({@code RFToHEConverter}, {@code L:RF_Used2}, {@code L:HE_Created2}, {@code D:inputDecay2}) are not
 * ported; the shipped defaults above are compiled in.</p>
 */
public class ConverterRfHeEntity extends BlockEntity implements IEnergyProvider, IPortManaged {
    /** {@code maxPower}. */
    public static final long MAX_POWER = 5_000_000L;
    /** {@code rfInput}. */
    public static final long RF_INPUT = 2L;
    /** {@code heOutput}. */
    public static final long HE_OUTPUT = 5L;
    /** {@code inputDecay}. */
    public static final double INPUT_DECAY = 0.0D;
    /** {@code new EnergyStorage(1_000_000, 1_000_000, 1_000_000)}. */
    public static final int RF_CAPACITY = 1_000_000;
    public static final int RF_TRANSFER = 1_000_000;

    public long power;
    public final ConverterEnergyStorage storage = new ConverterEnergyStorage(RF_CAPACITY, RF_TRANSFER, RF_TRANSFER);

    /** {@code IEnergyHandler} side: RF can only be pushed in, never taken out. */
    private final IEnergyStorage energyCapability = new IEnergyStorage() {
        @Override public int receiveEnergy(int maxReceive, boolean simulate) {
            return ConverterRfHeEntity.this.storage.receiveEnergy(maxReceive, simulate);
        }
        @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return ConverterRfHeEntity.this.storage.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return ConverterRfHeEntity.this.storage.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    };
    private LazyOptional<IEnergyStorage> energyOptional = LazyOptional.of(() -> this.energyCapability);

    private boolean loaded = true;

    public ConverterRfHeEntity(BlockPos pos, BlockState state) {
        super(ConverterRegistration.MACHINE_CONVERTER_RF_HE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConverterRfHeEntity converter) {
        converter.tick();
    }

    /** {@code setupPowerPorts(getPorts())} group; {@code getPorts()} is {@code TilePortShapes.around}. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    public PortDef[] getPorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    /** {@code TileEntityConverterRfHe.updateEntity}, server side, minus the packet work. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupPowerPorts(getPorts());
            this.ports.updateAllPorts(serverLevel);
            this.ports.providePower(serverLevel);
        }

        long rfCreated = Math.min(this.storage.getEnergyStored(), (MAX_POWER - this.power) * RF_INPUT / HE_OUTPUT);
        this.storage.setEnergyStored((int) (this.storage.getEnergyStored() - rfCreated));
        this.power += rfCreated * HE_OUTPUT / RF_INPUT;
        if (this.storage.getEnergyStored() > 0) {
            this.storage.extractEnergy((int) Math.ceil(this.storage.getEnergyStored() * INPUT_DECAY), false);
        }
        if (rfCreated > 0) this.setChanged();
    }

    /// UNINOS POWER NETWORK ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    /// CAPABILITY ///

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && capability == ForgeCapabilities.ENERGY) return this.energyOptional.cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.energyOptional = LazyOptional.of(() -> this.energyCapability);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        this.energyOptional.invalidate();
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.power = tag.getLong("power");
        this.storage.readFromNBT(tag);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", this.power);
        this.storage.writeToNBT(tag);
    }
}
