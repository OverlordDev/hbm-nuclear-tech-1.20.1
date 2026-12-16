package com.hbm.port.machine.turbine;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
 * {@code 0.5e8} HE and the STEAM {@link FT_Coolable} step (100 mB steam -> 1 mB spent steam,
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
public class IndustrialTurbineEntity extends BlockEntity implements IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable{
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 3, worldPosition.getY(), worldPosition.getZ() - 3,
                worldPosition.getX() + 4, worldPosition.getY() + 3, worldPosition.getZ() + 4);
    }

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
    /** Original client animation state: {@code rotor/lastRotor}. */
    public float rotor;
    public float lastRotor;

    private boolean loaded = true;
    private int syncTimer;

    public IndustrialTurbineEntity(BlockPos pos, BlockState state) {
        super(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialTurbineEntity turbine) {
        turbine.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, IndustrialTurbineEntity turbine) {
        turbine.tickClientAnimation();
    }

    /** Original {@code TileEntityMachineIndustrialTurbine.onClientTick} rotor branch. */
    public void tickClientAnimation() {
        this.lastRotor = this.rotor;
        float speed = this.spin >= 0.5D ? 30F : (float) (Math.pow(this.spin * 2D, 0.5D) * 30D);
        this.rotor += speed;
        if (this.rotor >= 360F) {
            this.lastRotor -= 360F;
            this.rotor -= 360F;
        }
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
            FT_Coolable trait = in.getTrait(FT_Coolable.class);
            double eff = trait.getEfficiency(CoolingType.TURBINE) * this.getEfficiency();
            if (eff > 0) {
                this.tanks[1].setTankType(trait.coolsTo);
                int inputOps = (int) (Math.min(Math.ceil(this.tanks[0].getFill() * CONSUMPTION_PERCENT), this.tanks[0].getFill()) / trait.amountReq);
                int outputOps = (this.tanks[1].getMaxFill() - this.tanks[1].getFill()) / trait.amountProduced;
                int ops = Math.min(inputOps, outputOps);
                if (ops > 0) {
                    this.tanks[0].setFill(this.tanks[0].getFill() - ops * trait.amountReq);
                    this.tanks[1].setFill(this.tanks[1].getFill() + ops * trait.amountProduced);
                    this.generatePower((long) (ops * trait.heatEnergy * eff), ops * trait.amountReq);
                }
                this.info[0] = ops * trait.amountReq;
                this.info[1] = ops * trait.amountProduced;
                this.info[2] = ops * trait.heatEnergy * eff;
                valid = true;
                this.operational = ops > 0;
            }
        }

        this.onServerTick();

        if (!valid) this.tanks[1].setTankType(HbmFluids.NONE);
        this.setChanged();
        if (++this.syncTimer >= 150) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /**
     * {@code TileEntityMachineIndustrialTurbine.generatePower}: remembers the theoretical ceiling
     * of the current tank size and stores the generated heat in the flywheel.
     */
    public void generatePower(long power, int steamConsumed) {
        FT_Coolable trait = this.tanks[0].getTankType().getTrait(FT_Coolable.class);
        if (trait == null) return;
        double eff = trait.getEfficiency(CoolingType.TURBINE) * this.getEfficiency();
        int maxOps = (int) Math.ceil((this.tanks[0].getMaxFill() * CONSUMPTION_PERCENT) / trait.amountReq);
        this.maxPower = (long) (maxOps * trait.heatEnergy * eff);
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
        FT_Coolable trait = type.getTrait(FT_Coolable.class);
        return trait != null && trait.getEfficiency(CoolingType.TURBINE) > 0 && trait.coolsTo != null;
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

    /** Original serialize: both tanks, the power buffer and {@code spin}. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putLong("power", this.powerBuffer);
        tag.putDouble("spin", this.spin);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
        this.powerBuffer = tag.getLong("power");
        this.spin = tag.getDouble("spin");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
}
