package com.hbm.port.machine.condenser;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityCondenser}: the single-block steam condenser
 * that turns SPENTSTEAM back into WATER, closing the steam loop.
 *
 * <p>Values are the original ones: a 100 mB SPENTSTEAM input tank and a 100 mB WATER output tank
 * (both kept as mutable config statics like {@code inputTankSize}/{@code outputTankSize}), and the
 * original update order. Every server tick the machine converts
 * {@code min(inputFill, maxFill - outputFill)} mB one-to-one, sets {@code waterTimer} to 20 when
 * that amount is positive, and lets the timer count down by one every tick before the conversion.
 * There is no power requirement, no GUI and no explosion, exactly like the original.</p>
 *
 * <p>The original registers one generic port group with {@code TilePortShapes.around(x, y, z)},
 * i.e. connections on all six faces. The port's nodespace model discovers machines through their
 * six neighbours instead of {@code TilePort} proxies, so the equivalent is
 * {@link #getPorts()} plus {@link #canConnect(HbmFluid, Direction)} accepting the two tank fluids
 * on every side.</p>
 *
 * <p>NBT uses the original keys: the input tank is stored under {@code water} and the output tank
 * under {@code steam} (the original names them after the base turbine tanks even though they hold
 * spent steam and water here). The transient {@code waterTimer}, {@code age} and {@code throughput}
 * are not saved, exactly like the original, which only serializes them for the client.</p>
 */
public class CondenserEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable{
    /** {@code TileEntityCondenser.inputTankSize}, a config value in the original. */
    public static int inputTankSize = 100;
    /** {@code TileEntityCondenser.outputTankSize}, a config value in the original. */
    public static int outputTankSize = 100;
    /** {@code TileEntityCondenser}: {@code this.waterTimer = 20}. */
    public static final int WATER_TIMER_TICKS = 20;

    /** {@code TileEntityCondenser.tanks}: index 0 receives SPENTSTEAM, index 1 sends WATER. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.SPENTSTEAM, inputTankSize),
            new HbmFluidTank(HbmFluids.WATER, outputTankSize)
    };

    /** Original client animation counter, advanced every tick and wrapped at 2. */
    public int age;
    /** Original conversion pulse: 20 on a converting tick, then one less each idle tick. */
    public int waterTimer;
    /** Original {@code throughput}: the amount converted by the last tick. */
    public int throughput;

    private boolean loaded = true;

    public CondenserEntity(BlockPos pos, BlockState state) {
        super(CondenserRegistration.MACHINE_CONDENSER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CondenserEntity condenser) {
        condenser.tick();
    }

    /** {@code TileEntityCondenser.updateEntity}, server side, minus ports and network packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.age++;
        if (this.age >= 2) this.age = 0;

        if (this.waterTimer > 0) this.waterTimer--;

        int convert = Math.min(this.tanks[0].getFill(), this.tanks[1].getMaxFill() - this.tanks[1].getFill());
        this.throughput = convert;

        if (convert > 0) {
            this.tanks[0].setFill(this.tanks[0].getFill() - convert);
            this.waterTimer = WATER_TIMER_TICKS;
            this.tanks[1].setFill(this.tanks[1].getFill() + convert);
        }
        // The fluid network can drain the output without passing through tick(); keep the chunk
        // dirty every tick like the other ported fluid machines so that change is persisted.
        this.setChanged();
    }

    public HbmFluidTank inputTank() { return this.tanks[0]; }
    public HbmFluidTank outputTank() { return this.tanks[1]; }

    /**
     * The two typed port groups of the original: the receiving port carries SPENTSTEAM and the
     * sending port carries WATER, both {@code TilePortShapes.around} groups on all six faces.
     */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && (type == HbmFluids.SPENTSTEAM || type == HbmFluids.WATER);
    }

    /**
     * {@code TilePortShapes.around(x, y, z)}: one port group over every face. The original
     * {@code PortDef} stores the machine position plus six connection cells; this flattened list is
     * the same set of six connections used by the port's neighbour scan.
     */
    public List<Port> getPorts() {
        List<Port> ports = new ArrayList<>(6);
        for (Direction side : Direction.values()) ports.add(new Port(this.worldPosition.relative(side), side));
        return List.copyOf(ports);
    }

    /** Connection cell plus the face it lies on. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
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

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
    }
}
