package com.hbm.port.machine.converters;

import com.hbm.port.api.energy.IEnergyReceiver;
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
 * Port of {@code com.hbm.tileentity.network.TileEntityConverterHeRf} (117): consumes HE through the
 * UNINOS network and produces RF (Forge Energy) in a 1,000,000 RF buffer.
 *
 * <p>Values are the original ones: {@code maxPower = 5,000,000} HE, {@code heInput = 5},
 * {@code rfOutput = 1}, {@code inputDecay = 0.0} and
 * {@code new EnergyStorage(1_000_000, 1_000_000, 1_000_000)}. Every tick the converter creates
 * {@code min(capacity - stored, power / 5 * 1)} RF, subtracts {@code rfCreated * 5} HE (integer
 * arithmetic, exactly like the original) and then hands RF to every neighbouring Forge Energy
 * handler, up to 1,000,000 RF per side per tick. External FE consumers may also extract from the
 * buffer directly, as the original {@code IEnergyHandler.extractEnergy} allowed.</p>
 *
 * <p>The original serialises its {@code power} under {@code power} and the CoFH storage under
 * {@code Energy}. The config hooks ({@code HEToRFConverter}, {@code L:HE_Used}, {@code L:RF_Created},
 * {@code D:inputDecay2}) are not ported; the shipped defaults above are compiled in.</p>
 */
public class ConverterHeRfEntity extends BlockEntity implements IEnergyReceiver, IPortManaged {
    /** {@code maxPower}. */
    public static final long MAX_POWER = 5_000_000L;
    /** {@code heInput}. */
    public static final long HE_INPUT = 5L;
    /** {@code rfOutput}. */
    public static final long RF_OUTPUT = 1L;
    /** {@code inputDecay}. */
    public static final double INPUT_DECAY = 0.0D;
    /** {@code new EnergyStorage(1_000_000, 1_000_000, 1_000_000)}. */
    public static final int RF_CAPACITY = 1_000_000;
    public static final int RF_TRANSFER = 1_000_000;

    public long power;
    public final ConverterEnergyStorage storage = new ConverterEnergyStorage(RF_CAPACITY, RF_TRANSFER, RF_TRANSFER);

    /** {@code IEnergyHandler} side: RF can only be taken out, never pushed in. */
    private final IEnergyStorage energyCapability = new IEnergyStorage() {
        @Override public int receiveEnergy(int maxReceive, boolean simulate) { return 0; }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            return ConverterHeRfEntity.this.storage.extractEnergy(maxExtract, simulate);
        }
        @Override public int getEnergyStored() { return ConverterHeRfEntity.this.storage.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return ConverterHeRfEntity.this.storage.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return false; }
    };
    private LazyOptional<IEnergyStorage> energyOptional = LazyOptional.of(() -> this.energyCapability);

    private boolean loaded = true;

    public ConverterHeRfEntity(BlockPos pos, BlockState state) {
        super(ConverterRegistration.MACHINE_CONVERTER_HE_RF_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConverterHeRfEntity converter) {
        converter.tick();
    }

    /** {@code setupPowerPorts(getPorts())} group; {@code getPorts()} is {@code TilePortShapes.around}. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    public PortDef[] getPorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    /** {@code TileEntityConverterHeRf.updateEntity}, server side, minus the packet work. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupPowerPorts(getPorts());
            this.ports.updateAllPorts(serverLevel);
            this.ports.receivePower(serverLevel);
        }

        long rfCreated = Math.min(this.storage.getMaxEnergyStored() - this.storage.getEnergyStored(),
                this.power / HE_INPUT * RF_OUTPUT);
        this.power -= rfCreated * HE_INPUT / RF_OUTPUT;
        this.storage.setEnergyStored((int) (this.storage.getEnergyStored() + rfCreated));
        if (this.power > 0) this.power *= (1D - INPUT_DECAY);
        boolean changed = rfCreated > 0;

        for (Direction dir : Direction.values()) {
            BlockEntity neighbour = this.level.getBlockEntity(this.worldPosition.relative(dir));
            if (neighbour == null) continue;
            IEnergyStorage receiver = neighbour.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).orElse(null);
            if (receiver == null) continue;

            int maxExtract = this.storage.getMaxExtract();
            int maxAvailable = this.storage.extractEnergy(maxExtract, true);
            int energyTransferred = receiver.receiveEnergy(maxAvailable, false);
            this.storage.extractEnergy(energyTransferred, false);
            if (energyTransferred > 0) changed = true;
        }

        if (changed) this.setChanged();
    }

    /// UNINOS POWER NETWORK ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    /** {@code getPriority()}: {@code ConnectionPriority.LOW}. */
    @Override public ConnectionPriority getPriority() { return ConnectionPriority.LOW; }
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

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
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
