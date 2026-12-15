package com.hbm.port.machine.deuterium;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityDeuteriumExtractor}: a 10,000 HE water electrolyser that turns WATER into
 * HEAVYWATER at the original rate.
 *
 * <p>The original constructor sets {@code tanks[0] = WATER 1,000} and {@code tanks[1] =
 * HEAVYWATER 100}; {@code getMaxPower()} is 10,000 and every working tick removes
 * {@code getMaxPower() / 20 = 500} HE. The conversion is copied verbatim:
 * {@code convert = min(heavyMax, waterFill) / 50}, capped by the free heavy water capacity, then
 * {@code water -= convert * 50} and {@code heavy += convert}. At most two millibuckets are produced
 * per tick because the heavy tank only holds 100.</p>
 *
 * <p>The original implements {@code IFluidStandardTransceiverMK2} with the whole {@code tanks}
 * array, receives WATER and sends HEAVYWATER; all six faces are connectable. The tower subclass
 * reuses all of this with its own capacities, power buffer and port layout.</p>
 */
public class DeuteriumExtractorEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardTransceiver, IFluidCopiable, IPortManaged {
    public static final int WATER_CAPACITY = 1_000;
    public static final int HEAVY_CAPACITY = 100;
    public static final long MAX_POWER = 10_000L;

    public long power;
    public final HbmFluidTank[] tanks;
    private final long maxPower;

    public DeuteriumExtractorEntity(BlockPos pos, BlockState state) {
        this(DeuteriumRegistration.DEUTERIUM_EXTRACTOR_ENTITY.get(), pos, state,
                WATER_CAPACITY, HEAVY_CAPACITY, MAX_POWER);
    }

    protected DeuteriumExtractorEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            int waterCapacity, int heavyCapacity, long maxPower) {
        super(type, pos, state);
        this.tanks = new HbmFluidTank[]{
                new HbmFluidTank(HbmFluids.WATER, waterCapacity),
                new HbmFluidTank(HbmFluids.HEAVYWATER, heavyCapacity)
        };
        this.maxPower = maxPower;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DeuteriumExtractorEntity extractor) {
        extractor.tick();
    }

    /** {@code setupAllPorts}/{@code updatePortPIFIFO} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    /** {@code getPorts()}: {@code TilePortShapes.around} here; the tower overrides with its layout. */
    public PortDef[] getTilePorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    /** {@code TileEntityDeuteriumExtractor.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }
        if (this.hasPower() && this.hasEnoughWater() && this.tanks[1].getMaxFill() > this.tanks[1].getFill()) {
            int convert = Math.min(this.tanks[1].getMaxFill(), this.tanks[0].getFill()) / 50;
            convert = Math.min(convert, this.tanks[1].getMaxFill() - this.tanks[1].getFill());

            // Dividing first and then multiplying removes the rounding of the original.
            this.tanks[0].setFill(this.tanks[0].getFill() - convert * 50);
            this.tanks[1].setFill(this.tanks[1].getFill() + convert);
            this.power -= this.getMaxPower() / 20;
        }
        this.setChanged();
    }

    /** {@code hasPower()}: the working cycle needs one tick of the 20-tick buffer. */
    public boolean hasPower() {
        return this.power >= this.getMaxPower() / 20;
    }

    /** {@code hasEnoughWater()}: at least 100 mB must be present. */
    public boolean hasEnoughWater() {
        return this.tanks[0].getFill() >= 100;
    }

    /// ENERGY NETWORK ///
    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return this.maxPower; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// FLUID NETWORK ///
    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && (type == HbmFluids.WATER || type == HbmFluids.HEAVYWATER);
    }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "heavyWater");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "heavyWater");
    }
}
