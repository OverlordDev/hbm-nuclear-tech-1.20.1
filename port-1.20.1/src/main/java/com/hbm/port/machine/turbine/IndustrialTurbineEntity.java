package com.hbm.port.machine.turbine;

import com.hbm.port.api.energy.IEnergyProvider;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityTurbineBase} plus
 * {@code TileEntityMachineIndustrialTurbine}, without the parts that are out of scope for this
 * slice: the rotor/TESR rendering, the audio loop, the lever that switches to the hot steam
 * variants, redstone-over-radio, OpenComputers and the config-driven tank sizes.
 *
 * <p>Values are the original ones: a 750,000 mB STEAM input tank, a 3,000,000 mB SPENTSTEAM output
 * tank, {@code efficiency = 1.0}, {@code consumptionPercent = 0.2}, a flywheel of
 * {@code 0.5e8} HE and the STEAM {@code FT_Coolable} step (100 mB steam -> 1 mB spent steam,
 * 200 HE, TURBINE efficiency 1.0). Every tick up to 20% of the input fill is consumed in whole
 * 100 mB operations, limited by the input, the output space and the flywheel logic below.</p>
 *
 * <p>{@link #generatePower} records the theoretical per-tick ceiling in {@link #maxPower} and adds
 * the generated heat to the flywheel. {@link #onServerTick} then derives {@link #spin} from the
 * flywheel, releases {@code min(max(spin, 0.05) * maxPower, flywheel_energy)} and exposes exactly
 * that amount as {@link #powerBuffer}; {@link #getPower()} and {@link #getMaxPower()} both return
 * the buffer so a {@code PowerNet} can drain it, exactly like the original.</p>
 *
 * <p>NBT uses the original keys: {@code water} for the input tank and {@code steam} for the output
 * tank (the base class names the first tank "water" even on the turbine), {@code power}, and the
 * subclass keys {@code lastPowerTarget}, {@code flywheel_energy}, {@code maxPower} and
 * {@code spin}.</p>
 */
public class IndustrialTurbineEntity extends BlockEntity implements IFluidStandardTransceiver, IEnergyProvider {
    /** {@code TileEntityMachineIndustrialTurbine.inputTankSize}. */
    public static final int INPUT_CAPACITY = 750_000;
    /** {@code TileEntityMachineIndustrialTurbine.outputTankSize}. */
    public static final int OUTPUT_CAPACITY = 3_000_000;
    /** {@code TileEntityMachineIndustrialTurbine.efficiency}. */
    public static final double EFFICIENCY = 1.0D;
    /** {@code TileEntityTurbineBase.consumptionPercent()} for the industrial turbine. */
    public static final double CONSUMPTION_PERCENT = 0.2D;
    /** {@code TileEntityMachineIndustrialTurbine.FLYWHEEL_MAX_ENERGY}. */
    public static final double FLYWHEEL_MAX_ENERGY = 0.5e8;
    /** {@code FT_Coolable.amountReq} of STEAM. */
    public static final int STEAM_PER_OPERATION = 100;
    /** {@code FT_Coolable.amountProduced} of STEAM. */
    public static final int SPENTSTEAM_PER_OPERATION = 1;
    /** {@code FT_Coolable.heatEnergy} of STEAM. */
    public static final int HEAT_PER_OPERATION = 200;
    /** {@code FT_Coolable.CoolingType.TURBINE} efficiency of STEAM. */
    public static final double TURBINE_EFFICIENCY = 1.0D;

    /** {@code TileEntityTurbineBase.tanks}: index 0 receives steam, index 1 sends spent steam. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.STEAM, INPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.SPENTSTEAM, OUTPUT_CAPACITY)
    };

    public long powerBuffer;
    public boolean operational;
    /** The original {@code info} triple: consumed mB, produced mB and generated HE of the tick. */
    public double[] info = new double[3];

    public double spin;
    public long maxPower;
    public long lastPowerTarget;
    public long flywheel_energy;

    private boolean loaded = true;

    public IndustrialTurbineEntity(BlockPos pos, BlockState state) {
        super(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialTurbineEntity turbine) {
        turbine.tick();
    }

    /** {@code TileEntityTurbineBase.updateEntity} plus {@code onServerTick}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.powerBuffer = 0L;
        this.info = new double[3];
        this.operational = false;

        HbmFluid in = this.tanks[0].getTankType();
        boolean valid = false;
        if (isTurbineInput(in)) {
            double eff = TURBINE_EFFICIENCY * this.getEfficiency();
            if (eff > 0) {
                this.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
                int inputOps = (int) (Math.min(Math.ceil(this.tanks[0].getFill() * CONSUMPTION_PERCENT), this.tanks[0].getFill()) / STEAM_PER_OPERATION);
                int outputOps = (this.tanks[1].getMaxFill() - this.tanks[1].getFill()) / SPENTSTEAM_PER_OPERATION;
                int ops = Math.min(inputOps, outputOps);
                if (ops > 0) {
                    this.tanks[0].setFill(this.tanks[0].getFill() - ops * STEAM_PER_OPERATION);
                    this.tanks[1].setFill(this.tanks[1].getFill() + ops * SPENTSTEAM_PER_OPERATION);
                    this.generatePower((long) (ops * HEAT_PER_OPERATION * eff), ops * STEAM_PER_OPERATION);
                }
                this.info[0] = ops * STEAM_PER_OPERATION;
                this.info[1] = ops * SPENTSTEAM_PER_OPERATION;
                this.info[2] = ops * HEAT_PER_OPERATION * eff;
                valid = true;
                this.operational = ops > 0;
            }
        }

        this.onServerTick();

        if (!valid) this.tanks[1].setTankType(HbmFluids.NONE);
        this.setChanged();
    }

    /**
     * {@code TileEntityMachineIndustrialTurbine.generatePower}: remembers the theoretical ceiling
     * of the current tank size and stores the generated heat in the flywheel.
     */
    public void generatePower(long power, int steamConsumed) {
        double eff = TURBINE_EFFICIENCY * this.getEfficiency();
        int maxOps = (int) Math.ceil((this.tanks[0].getMaxFill() * CONSUMPTION_PERCENT) / STEAM_PER_OPERATION);
        this.maxPower = (long) (maxOps * HEAT_PER_OPERATION * eff);
        this.flywheel_energy += power;
    }

    /** {@code TileEntityMachineIndustrialTurbine.onServerTick}: release power from the flywheel. */
    public void onServerTick() {
        this.spin = (double) this.flywheel_energy / FLYWHEEL_MAX_ENERGY;
        this.lastPowerTarget = Math.min((long) (Math.max(this.spin, 0.05D) * this.maxPower), this.flywheel_energy);
        this.flywheel_energy -= this.lastPowerTarget;
        this.powerBuffer = this.lastPowerTarget;
    }

    /** {@code TileEntityTurbineBase.getEfficiency}. */
    public double getEfficiency() {
        return EFFICIENCY;
    }

    /** {@code TileEntityMachineIndustrialTurbine.consumptionPercent}. */
    public double consumptionPercent() {
        return CONSUMPTION_PERCENT;
    }

    /**
     * {@code FT_Coolable} with a positive TURBINE efficiency: only STEAM exists in this slice, so
     * HOTSTEAM/SUPERHOTSTEAM/ULTRAHOTSTEAM are deliberately not accepted yet.
     */
    public static boolean isTurbineInput(HbmFluid type) {
        return type == HbmFluids.STEAM;
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(IndustrialTurbineBlock.FACING);
    }

    /** {@code TileEntityMachineIndustrialTurbine.getFluidPorts()}, core-relative. */
    public List<TurbineLayout.Port> getFluidPorts() {
        return TurbineLayout.fluidPorts(this.worldPosition, this.getFacing());
    }

    /** {@code TileEntityMachineIndustrialTurbine.getPowerPorts()}, core-relative. */
    public List<TurbineLayout.Port> getPowerPorts() {
        return TurbineLayout.powerPorts(this.worldPosition, this.getFacing());
    }

    /** {@code TileEntityTurbineBase.canConnect(dir)}: only the rear face carries the power port. */
    @Override
    public boolean canConnect(Direction side) {
        return side == this.getFacing().getOpposite();
    }

    /**
     * {@code TileEntityMachineIndustrialTurbine.canConnect(type, dir)}: coolable steam and the
     * turbine's own SPENTSTEAM, never on the front or rear face.
     */
    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        if (type == null || side == null) return false;
        if (!isTurbineInput(type) && type != HbmFluids.SPENTSTEAM) return false;
        Direction facing = this.getFacing();
        return side != facing && side != facing.getOpposite();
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
    @Override public long getPower() { return this.powerBuffer; }
    @Override public long getMaxPower() { return this.powerBuffer; }
    @Override public void setPower(long power) { this.powerBuffer = power; }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
        this.powerBuffer = tag.getLong("power");
        this.lastPowerTarget = tag.getLong("lastPowerTarget");
        this.flywheel_energy = tag.getLong("flywheel_energy");
        this.maxPower = tag.getLong("maxPower");
        this.spin = tag.getDouble("spin");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putLong("power", this.powerBuffer);
        tag.putLong("lastPowerTarget", this.lastPowerTarget);
        tag.putLong("flywheel_energy", this.flywheel_energy);
        tag.putLong("maxPower", this.maxPower);
        tag.putDouble("spin", this.spin);
    }
}
