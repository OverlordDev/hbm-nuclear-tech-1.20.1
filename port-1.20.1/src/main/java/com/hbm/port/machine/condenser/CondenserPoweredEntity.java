package com.hbm.port.machine.condenser;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityCondenserPowered}: the multiblock
 * high-power steam condenser that converts SPENTSTEAM back into WATER while consuming HE.
 *
 * <p>Values are the original ones: a 1,000,000 mB SPENTSTEAM input tank and a 1,000,000 mB WATER
 * output tank (both kept as mutable config statics named {@code inputTankSizeP} /
 * {@code outputTankSizeP}), a 10,000,000 HE buffer and a {@code powerConsumption} of 10 HE per mB.
 * Every server tick converts {@code min(inputFill, maxFill - outputFill)} mB one-to-one, but only
 * when {@code power >= convert * powerConsumption * 0.95}; the 5% tolerance is the original
 * {@code extraCondition}. {@code postConvert} always subtracts the full price and clamps the
 * buffer at 0, so a conversion accepted by the tolerance can empty the buffer.</p>
 *
 * <p>Ports come from {@link CondenserPoweredLayout#ports}: six cells at height 1, each the
 * counterpart of the original {@code TileEntityProxyCombo().power().fluid()}. Both networks are
 * accepted there; the core itself is the {@link IEnergyReceiver} and the
 * {@link IFluidStandardTransceiver}.</p>
 *
 * <p>NBT keeps the original keys: {@code water} for the SPENTSTEAM input tank, {@code steam} for
 * the WATER output tank and {@code power} for the buffer. The transient {@code age},
 * {@code waterTimer} and {@code throughput} are not saved, exactly like the original.</p>
 */
public class CondenserPoweredEntity extends BlockEntity implements IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable{
    /** {@code TileEntityCondenserPowered.maxPower}, a config value in the original. */
    public static long maxPower = 10_000_000L;
    /** {@code TileEntityCondenserPowered.inputTankSizeP}, a config value in the original. */
    public static int inputTankSizeP = 1_000_000;
    /** {@code TileEntityCondenserPowered.outputTankSizeP}, a config value in the original. */
    public static int outputTankSizeP = 1_000_000;
    /** {@code TileEntityCondenserPowered.powerConsumption}: HE per mB. */
    public static int powerConsumption = 10;
    /** {@code TileEntityCondenser}: {@code this.waterTimer = 20}. */
    public static final int WATER_TIMER_TICKS = 20;

    /** {@code tanks}: index 0 receives SPENTSTEAM, index 1 sends WATER. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.SPENTSTEAM, inputTankSizeP),
            new HbmFluidTank(HbmFluids.WATER, outputTankSizeP)
    };

    public long power;
    /** Original client animation counter, advanced every tick and wrapped at 2. */
    public int age;
    /** Original conversion pulse: 20 on a converting tick, then one less each idle tick. */
    public int waterTimer;
    /** Original {@code throughput}: the amount offered to conversion by the last tick. */
    public int throughput;

    private boolean loaded = true;

    public CondenserPoweredEntity(BlockPos pos, BlockState state) {
        super(CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CondenserPoweredEntity condenser) {
        condenser.tick();
    }

    /** {@code TileEntityCondenser.updateEntity} plus the powered subclass hooks, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.age++;
        if (this.age >= 2) this.age = 0;

        if (this.waterTimer > 0) this.waterTimer--;

        int convert = Math.min(this.tanks[0].getFill(), this.tanks[1].getMaxFill() - this.tanks[1].getFill());
        this.throughput = convert;

        if (this.extraCondition(convert)) {
            this.tanks[0].setFill(this.tanks[0].getFill() - convert);
            if (convert > 0) this.waterTimer = WATER_TIMER_TICKS;
            this.tanks[1].setFill(this.tanks[1].getFill() + convert);
            this.postConvert(convert);
        }
        // The fluid network can drain the output without passing through tick(); keep the chunk
        // dirty every tick like the other ported fluid machines so that change is persisted.
        this.setChanged();
    }

    /** {@code TileEntityCondenserPowered.extraCondition}: the original 0.95 tolerance. */
    public boolean extraCondition(int convert) {
        return this.power >= (convert * powerConsumption) * 0.95D;
    }

    /** {@code TileEntityCondenserPowered.postConvert}. */
    public void postConvert(int convert) {
        this.power -= (long) convert * powerConsumption;
        if (this.power < 0) this.power = 0;
    }

    /** {@code TileEntityCondenserPowered.getPorts()}, core-relative. */
    public List<CondenserPoweredLayout.Port> getPorts() {
        return CondenserPoweredLayout.ports(this.worldPosition, this.getFacing());
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(CondenserPoweredBlock.FACING);
    }

    public HbmFluidTank inputTank() { return this.tanks[0]; }
    public HbmFluidTank outputTank() { return this.tanks[1]; }

    /** The original proxy groups carry both tanks, so either tank fluid is accepted on a port. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && (type == HbmFluids.SPENTSTEAM || type == HbmFluids.WATER);
    }

    /// FLUID NETWORK ///
    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// ENERGY NETWORK ///
    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return maxPower; }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
        this.power = tag.getLong("power");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putLong("power", this.power);
    }
}
