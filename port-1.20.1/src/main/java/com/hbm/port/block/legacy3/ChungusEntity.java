package com.hbm.port.block.legacy3;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port of {@code TileEntityChungus} plus the concrete parts of {@code TileEntityTurbineBase}:
 * two 1,000,000,000 mB tanks (STEAM in, SPENTSTEAM out), efficiency 0.85, consumptionPercent 1.0,
 * the four-type compressor lever cycle and the original {@code water}/{@code steam}/{@code power}
 * NBT keys. The client rotor/audio animation is not synced in this slice; server mechanics are
 * complete.
 */
public class ChungusEntity extends BlockEntity implements IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable{
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityChungus.inputTankSize}. */
    public static final int INPUT_TANK_SIZE = 1_000_000_000;
    /** {@code TileEntityChungus.outputTankSize}. */
    public static final int OUTPUT_TANK_SIZE = 1_000_000_000;
    /** {@code TileEntityChungus.efficiency}. */
    public static final double EFFICIENCY = 0.85D;
    /** {@code TileEntityChungus.consumptionPercent}. */
    public static final double CONSUMPTION_PERCENT = 1.0D;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.STEAM, INPUT_TANK_SIZE),
            new HbmFluidTank(HbmFluids.SPENTSTEAM, OUTPUT_TANK_SIZE)
    };
    public long powerBuffer;
    public boolean operational;
    public double[] info = new double[3];
    private int turnTimer;
    public float rotor;
    public float lastRotor;
    public float fanAcceleration;
    private final float audioDesync;
    private boolean loaded = true;
    private final LazyOptional<net.minecraftforge.energy.IEnergyStorage> energyCap;

    public ChungusEntity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.CHUNGUS_ENTITY.get(), pos, state);
        this.audioDesync = new Random().nextFloat() * 0.05F;
        this.energyCap = LazyOptional.of(() -> new Legacy3EnergyStorage(this, false, true));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChungusEntity chungus) {
        chungus.tick();
    }

    public double consumptionPercent() { return CONSUMPTION_PERCENT; }
    public double getEfficiency() { return EFFICIENCY; }

    /** {@code TileEntityTurbineBase.updateEntity}. */
    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            this.clientTick();
            return;
        }
        this.loaded = true;
        this.powerBuffer = 0L;
        this.info = new double[3];
        this.operational = false;
        HbmFluid in = this.tanks[0].getTankType();
        boolean valid = false;
        if (in != null && in.hasTrait(FT_Coolable.class)) {
            FT_Coolable trait = in.getTrait(FT_Coolable.class);
            double eff = trait.getEfficiency(CoolingType.TURBINE) * this.getEfficiency();
            if (eff > 0) {
                this.tanks[1].setTankType(trait.coolsTo);
                int inputOps = (int) (Math.min(Math.ceil(this.tanks[0].getFill() * this.consumptionPercent()),
                        this.tanks[0].getFill()) / trait.amountReq);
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
    }

    /** {@code TileEntityTurbineBase.generatePower}; the chungus only accumulates the buffer. */
    public void generatePower(long power, int steamConsumed) {
        this.powerBuffer += power;
    }

    /** {@code TileEntityChungus.onServerTick}. */
    public void onServerTick() {
        this.turnTimer--;
        if (this.operational) this.turnTimer = 25;
    }

    /** Client-side interpolation of the original {@code TileEntityChungus.onClientTick}, without audio. */
    public void clientTick() {
        this.lastRotor = this.rotor;
        this.rotor += this.fanAcceleration;
        if (this.rotor >= 360F) {
            this.rotor -= 360F;
            this.lastRotor -= 360F;
        }
        if (this.turnTimer > 0) {
            this.fanAcceleration = Math.max(0F, Math.min(25F, this.fanAcceleration += 0.075F + this.audioDesync));
        } else {
            this.fanAcceleration = Math.max(0F, Math.min(25F, this.fanAcceleration -= 0.1F));
        }
    }

    /** {@code TileEntityTurbineBase.onLeverPull}; {@code doesResizeCompressor()} is false for the chungus. */
    public void onLeverPull() {
        HbmFluid type = this.tanks[0].getTankType();
        if (type == HbmFluids.STEAM) {
            this.tanks[0].setTankType(HbmFluids.HOTSTEAM);
            this.tanks[1].setTankType(HbmFluids.STEAM);
        } else if (type == HbmFluids.HOTSTEAM) {
            this.tanks[0].setTankType(HbmFluids.SUPERHOTSTEAM);
            this.tanks[1].setTankType(HbmFluids.HOTSTEAM);
        } else if (type == HbmFluids.SUPERHOTSTEAM) {
            this.tanks[0].setTankType(HbmFluids.ULTRAHOTSTEAM);
            this.tanks[1].setTankType(HbmFluids.SUPERHOTSTEAM);
        } else if (type == HbmFluids.ULTRAHOTSTEAM) {
            this.tanks[0].setTankType(HbmFluids.STEAM);
            this.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        } else {
            this.tanks[0].setTankType(HbmFluids.STEAM);
            this.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        }
        this.setChanged();
    }

    /** {@code TileEntityChungus.canConnect(dir)}: horizontal faces only. */
    @Override
    public boolean canConnect(Direction side) {
        return side != null && side.getAxis().isHorizontal();
    }

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public long getPower() { return this.powerBuffer; }
    @Override public long getMaxPower() { return this.powerBuffer; }
    @Override public void setPower(long power) { this.powerBuffer = power; }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && capability == ForgeCapabilities.ENERGY) return this.energyCap.cast();
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCap.invalidate();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
        this.powerBuffer = tag.getLong("power");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putLong("power", this.powerBuffer);
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; }
}
