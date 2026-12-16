package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFusionBoiler}.
 *
 * <p>Values are the original ones: a 32,000 mB WATER input tank, a 32,000 mB SUPERHOTSTEAM output
 * tank, and the {@code fusionPower / heatReq} conversion with the original clamps. The conversion
 * reads the first {@link FT_Heatable} step of the input tank type and consumes
 * {@code steamCycles} mB of water to make the same amount of superheated steam; for water that is
 * the original 200 TU per 1 mB. Both tanks take part in the fluid network, the input as a receiver
 * and the output as a provider, and the machine tracks the received plasma only for display, so a
 * tick without plasma converts nothing.</p>
 *
 * <p>The original plays {@code hbm:block.boilerGroan} with a 1 in 200 chance per conversion; that
 * sound is not part of the port's sound assets yet, so it is omitted like the stage 1 audio loops.</p>
 */
public class FusionBoilerEntity extends BlockEntity implements IFluidStandardTransceiver, IFusionPowerReceiver {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 4, worldPosition.getY(), worldPosition.getZ() - 4,
                worldPosition.getX() + 5, worldPosition.getY() + 4, worldPosition.getZ() + 5);
    }

    /** {@code new FluidTank(Fluids.WATER, 32_000)}. */
    public static final int WATER_CAPACITY = 32_000;
    /** {@code new FluidTank(Fluids.SUPERHOTSTEAM, 32_000)}. */
    public static final int STEAM_CAPACITY = 32_000;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.WATER, WATER_CAPACITY),
            new HbmFluidTank(HbmFluids.SUPERHOTSTEAM, STEAM_CAPACITY)
    };

    public long plasmaEnergy;
    public long plasmaEnergySync;

    private boolean loaded = true;

    public FusionBoilerEntity(BlockPos pos, BlockState state) {
        super(FusionStage2Registration.FUSION_BOILER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionBoilerEntity boiler) {
        boiler.tick();
    }

    /** {@code TileEntityFusionBoiler.updateEntity}, server side. */
    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        this.loaded = true;

        this.plasmaEnergySync = this.plasmaEnergy;
        this.plasmaEnergy = 0L;

        BlockPos node = FusionMachineBlock.rearNode(this.worldPosition, this.getBlockState());
        Direction dir = FusionMachineBlock.facing(this.getBlockState()).getOpposite();
        FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, node, dir);
        FusionNodes.addReceiver(server, FusionNodes.Kind.PLASMA, node, this);
    }

    @Override public boolean receivesFusionPower() { return true; }

    @Override
    public void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b) {
        this.plasmaEnergy = fusionPower;
        this.convert(fusionPower);
    }

    /** The body of the original {@code receiveFusionPower}: water into superheated steam. */
    protected void convert(long fusionPower) {
        FT_Heatable trait = this.tanks[0].getTankType().getTrait(FT_Heatable.class);
        HeatingStep step = trait == null ? null : trait.getFirstStep();
        if (step == null || step.heatReq <= 0) return;

        int waterCycles = Math.min(this.tanks[0].getFill(), this.tanks[1].getMaxFill() - this.tanks[1].getFill());
        int steamCycles = (int) Math.min(fusionPower / (long) step.heatReq, (long) waterCycles);

        if (steamCycles <= 0) return;
        this.tanks[0].setFill(this.tanks[0].getFill() - steamCycles);
        this.tanks[1].setFill(this.tanks[1].getFill() + steamCycles);
        this.setChanged();
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    /** {@code TileEntityFusionBoiler.canConnect(type, dir)}: any face, water in, steam out. */
    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        return type == HbmFluids.WATER || type == HbmFluids.SUPERHOTSTEAM;
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }

    /// NBT AND SYNC ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
