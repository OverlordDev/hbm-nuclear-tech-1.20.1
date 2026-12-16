package com.hbm.port.machine.industrial;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.sound.LoopAudio;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityHeatBoilerIndustrial} without the parts that
 * are out of scope for this slice: the sky/fire heat-up ({@code TomSaveData}), the muffler, the
 * audio loop, the network packets, the redstone-over-radio values and the JSON machine config.
 *
 * <p>Values are the original ones: {@code maxHeat = 12,800,000}, {@code diffusion = 0.1}, a
 * 64,000 mB input tank and an output tank sized from the first {@code FT_Heatable} step of the
 * input fluid ({@code 64,000 * amountProduced / amountReq}). For water that is 6,400,000 mB of
 * steam with 200 TU per 1 mB; OIL heats into HOTOIL with 10 TU per 1 mB. Heat is pulled from a
 * block below that implements {@link IHeatSource} with {@code ceil(diff * diffusion)}, capped at
 * the remaining buffer; when no heat is pulled (including a source colder than the boiler) the
 * buffer decays by {@code max(heat / 1000, 1)} per tick, exactly like the original. Conversion is
 * limited by input, heat and output space.</p>
 *
 * <p>NBT uses the original {@code water}, {@code steam} and {@code heat} keys (the tank prefixes
 * add the usual {@code _max}, {@code _type} and {@code _p} sub-keys).</p>
 */
public class IndustrialBoilerEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable, IPortManaged {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 5, worldPosition.getZ() + 2);
    }

    /** {@code TileEntityHeatBoilerIndustrial.maxHeat}. */
    public static final int MAX_HEAT = 12_800_000;
    /** {@code TileEntityHeatBoilerIndustrial.diffusion}. */
    public static final double DIFFUSION = 0.1D;
    /** {@code new FluidTank(Fluids.WATER, 64_000)}. */
    public static final int WATER_CAPACITY = 64_000;
    /** {@code new FluidTank(Fluids.STEAM, 64_000 * 100)}. */
    public static final int STEAM_CAPACITY = WATER_CAPACITY * 100;

    /** {@code tanks}: index 0 receives the input fluid, index 1 sends the heated fluid. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.WATER, WATER_CAPACITY),
            new HbmFluidTank(HbmFluids.STEAM, STEAM_CAPACITY)
    };

    public int heat;
    public boolean isOn;
    /** Server loop state for the original {@code BOILER_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();

    private boolean loaded = true;

    public IndustrialBoilerEntity(BlockPos pos, BlockState state) {
        super(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IndustrialBoilerEntity boiler) {
        boiler.tick();
    }
    /** {@code setupFluidPorts}/{@code updatePortFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), IndustrialBoilerLayout.Port::pos, IndustrialBoilerLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityHeatBoilerIndustrial.updateEntity}, server side, minus ports/audio. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getTilePorts());
            this.ports.updatePortFIFO(serverLevel);
        }
        this.setupTanks();
        this.tryPullHeat();
        this.isOn = false;
        this.tryConvert();
        this.loopAudio.tick(this.level, this.worldPosition, this.isOn, LoopAudio.BOILER);
        this.setChanged();
    }

    /** {@code setupTanks}: derive the output tank from the first heating step of the input. */
    protected void setupTanks() {
        FT_Heatable trait = this.tanks[0].getTankType().getTrait(FT_Heatable.class);
        if (trait != null && trait.getEfficiency(HeatingType.BOILER) > 0 && trait.getFirstStep() != null) {
            HeatingStep step = trait.getFirstStep();
            this.tanks[1].setTankType(step.typeProduced);
            this.tanks[1].changeTankSize(this.tanks[0].getMaxFill() * step.amountProduced / step.amountReq);
            return;
        }

        this.tanks[0].setTankType(HbmFluids.NONE);
        this.tanks[1].setTankType(HbmFluids.NONE);
    }

    /** {@code tryPullHeat}: pull from below with diffusion, else decay. */
    protected void tryPullHeat() {
        if (this.level == null) return;
        BlockEntity below = this.level.getBlockEntity(this.worldPosition.below());

        if (below instanceof IHeatSource source) {
            int diff = source.getHeatStored() - this.heat;

            if (diff == 0) {
                return;
            }

            if (diff > 0) {
                diff = (int) Math.ceil(diff * DIFFUSION);
                diff = Math.min(diff, MAX_HEAT - this.heat);
                source.useUpHeat(diff);
                this.heat += diff;
                if (this.heat > MAX_HEAT) this.heat = MAX_HEAT;
                return;
            }
        }

        this.heat = Math.max(this.heat - Math.max(this.heat / 1000, 1), 0);
    }

    /** {@code tryConvert}, first heating step only. */
    protected void tryConvert() {
        FT_Heatable trait = this.tanks[0].getTankType().getTrait(FT_Heatable.class);
        if (trait == null || trait.getEfficiency(HeatingType.BOILER) <= 0 || trait.getFirstStep() == null) return;

        HeatingStep step = trait.getFirstStep();
        int heatReq = (int) Math.max(step.heatReq / trait.getEfficiency(HeatingType.BOILER), 1);
        int inputOps = this.tanks[0].getFill() / step.amountReq;
        int outputOps = (this.tanks[1].getMaxFill() - this.tanks[1].getFill()) / step.amountProduced;
        int heatOps = this.heat / heatReq;

        int ops = Math.min(inputOps, Math.min(outputOps, heatOps));

        this.tanks[0].setFill(this.tanks[0].getFill() - step.amountReq * ops);
        this.tanks[1].setFill(this.tanks[1].getFill() + step.amountProduced * ops);
        this.heat -= heatReq * ops;

        if (ops > 0 && this.level != null && this.level.random.nextInt(400) == 0) {
            HbmSounds.play(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 2D,
                    this.worldPosition.getZ() + 0.5D, "block.boilerGroan", 0.5F, 1.0F);
        }
        if (ops > 0) this.isOn = true;
    }

    /** {@code FT_Heatable} with a positive BOILER efficiency and at least one ported step. */
    public static boolean isBoilable(HbmFluid type) {
        FT_Heatable trait = type.getTrait(FT_Heatable.class);
        return trait != null && trait.getEfficiency(HeatingType.BOILER) > 0 && trait.getFirstStep() != null;
    }

    /** Identifier interaction: sets the input tank type when the type is heatable in a boiler. */
    public boolean setBoilerType(HbmFluid type) {
        if (!isBoilable(type)) return false;
        this.tanks[0].setTankType(type);
        this.setChanged();
        return true;
    }

    public HbmFluidTank waterTank() { return this.tanks[0]; }
    public HbmFluidTank steamTank() { return this.tanks[1]; }

    /** {@code getPorts()}: four lateral cells and the top centre. */
    public List<IndustrialBoilerLayout.Port> getPorts() {
        return IndustrialBoilerLayout.ports(this.worldPosition);
    }

    /// FLUID NETWORK ///
    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
        this.heat = tag.getInt("heat");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putInt("heat", this.heat);
    }
}
