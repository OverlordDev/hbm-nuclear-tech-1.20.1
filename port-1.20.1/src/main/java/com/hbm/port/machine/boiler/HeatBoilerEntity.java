package com.hbm.port.machine.boiler;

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
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityHeatBoiler} without the parts that are out
 * of scope for this slice: the explosion, the sky/fire heat-up, the muffler, the audio loop and
 * the redstone-over-radio/OpenComputers values.
 *
 * <p>Values are the original ones: {@code maxHeat = 3,200,000}, {@code diffusion = 0.1}, a
 * 16,000 mB WATER tank and a STEAM tank sized from the first {@code FT_Heatable} step of water
 * (16,000 * 100 / 1 = 1,600,000 mB). Heat is pulled from a block below that implements
 * {@link IHeatSource} with {@code ceil(diff * diffusion)}, capped at the remaining buffer; when no
 * heat is pulled (including a source that is colder than the boiler) the buffer decays by
 * {@code max(heat / 1000, 1)} per tick, exactly like the original. Conversion is the first
 * {@link FT_Heatable} step of the input fluid and its BOILER efficiency: for water 200 TU per
 * 1 mB into 100 mB of steam at 1.0, limited by water, heat and output space.</p>
 *
 * <p>NBT uses the original {@code water}, {@code steam} and {@code heat} keys (the tank prefixes
 * add the usual {@code _max}, {@code _type} and {@code _p} sub-keys).</p>
 */
public class HeatBoilerEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable{
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityHeatBoiler.maxHeat}. */
    public static final int MAX_HEAT = 3_200_000;
    /** {@code TileEntityHeatBoiler.diffusion}. */
    public static final double DIFFUSION = 0.1D;
    /** {@code new FluidTank(Fluids.WATER, 16_000)}. */
    public static final int WATER_CAPACITY = 16_000;

    /** {@code TileEntityHeatBoiler.tanks}: index 0 receives water, index 1 sends steam. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.WATER, WATER_CAPACITY),
            new HbmFluidTank(HbmFluids.STEAM, steamCapacity(WATER_CAPACITY, HbmFluids.WATER))
    };

    public int heat;
    public boolean isOn;
    /** Server loop state for the original {@code BOILER_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();

    private boolean loaded = true;

    public HeatBoilerEntity(BlockPos pos, BlockState state) {
        super(BoilerRegistration.MACHINE_BOILER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HeatBoilerEntity boiler) {
        boiler.tick();
    }

    /** {@code TileEntityHeatBoiler.updateEntity}, server side, minus ports/audio/explosion. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;
        this.setupTanks();
        this.tryPullHeat();
        this.isOn = false;
        this.tryConvert();
        this.loopAudio.tick(this.level, this.worldPosition, this.isOn, LoopAudio.BOILER);

        BlockState state = this.level.getBlockState(this.worldPosition);
        if (state.getValue(HeatBoilerBlock.LIT) != this.isOn) {
            this.level.setBlock(this.worldPosition, state.setValue(HeatBoilerBlock.LIT, this.isOn), 3);
        }
        this.setChanged();
    }

    /** {@code TileEntityHeatBoiler.setupTanks}: derive the output tank from the first heating step. */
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

    /** {@code TileEntityHeatBoiler.tryPullHeat}: pull from below with diffusion, else decay. */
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

    /** {@code TileEntityHeatBoiler.tryConvert}, first heating step only. */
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

    /** Output capacity derived from the first heating step, as {@code setupTanks} does. */
    private static int steamCapacity(int inputCapacity, HbmFluid type) {
        HeatingStep step = type.getTrait(FT_Heatable.class).getFirstStep();
        return inputCapacity * step.amountProduced / step.amountReq;
    }

    /** Identifier interaction: sets the water tank type when the type is boilable. */
    public boolean setBoilerType(HbmFluid type) {
        if (!isBoilable(type)) return false;
        this.tanks[0].setTankType(type);
        this.setChanged();
        return true;
    }

    public HbmFluidTank waterTank() { return this.tanks[0]; }
    public HbmFluidTank steamTank() { return this.tanks[1]; }

    /** {@code TileEntityHeatBoiler.getPorts()}: lateral sides and top of the core. */
    public List<Port> getPorts() {
        Direction facing = this.level == null ? this.getBlockState().getValue(HeatBoilerBlock.FACING)
                : this.level.getBlockState(this.worldPosition).getValue(HeatBoilerBlock.FACING);
        Direction lateral = HeatBoilerLayout.lateral(facing);
        return List.of(
                new Port(this.worldPosition.relative(lateral), lateral),
                new Port(this.worldPosition.relative(lateral.getOpposite()), lateral.getOpposite()),
                new Port(this.worldPosition.above(HeatBoilerLayout.HEIGHT), Direction.UP));
    }

    /** Port position plus the direction pointing away from the core. */
    public record Port(BlockPos pos, Direction side) { }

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
        this.heat = tag.getInt("heat");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putInt("heat", this.heat);
    }
}
