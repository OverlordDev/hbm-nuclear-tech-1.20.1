package com.hbm.port.machine.fusion;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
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
 * Port of {@code TileEntityFusionMHDT}.
 *
 * <p>Values are the original ones: the 4,000 mB perfluoromethyl coolant pair, a 1.35 plasma
 * efficiency, a 50 mB/tick coolant use, the 5,000,000 TU minimum plasma threshold with the halved
 * output below it, and {@code getMaxPower() == power} so the energy network can drain the whole
 * buffer of the tick. Cooling needs both 50 mB of cold coolant and 50 mB of free hot tank space;
 * the coolant is moved every tick the machine is cool, exactly like the original. The rotor
 * animation, the large-turbine audio loop and the config override of {@code MINIMUM_PLASMA} are not
 * ported, so the constant keeps the original default.</p>
 */
public class FusionMhdtEntity extends BlockEntity implements IEnergyProvider, IFluidStandardTransceiver, IFusionPowerReceiver {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 7, worldPosition.getY(), worldPosition.getZ() - 7,
                worldPosition.getX() + 8, worldPosition.getY() + 4, worldPosition.getZ() + 8);
    }

    /** {@code new FluidTank(Fluids.PERFLUOROMETHYL_COLD, 4_000)}. */
    public static final int COOLANT_CAPACITY = 4_000;
    /** {@code TileEntityFusionMHDT.PLASMA_EFFICIENCY}. */
    public static final double PLASMA_EFFICIENCY = 1.35D;
    /** {@code TileEntityFusionMHDT.COOLANT_USE}. */
    public static final int COOLANT_USE = 50;
    /** {@code TileEntityFusionMHDT.MINIMUM_PLASMA}, the default of the {@code L:minimumPlasma} config. */
    public static final long MINIMUM_PLASMA = 5_000_000L;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.PERFLUOROMETHYL_COLD, COOLANT_CAPACITY),
            new HbmFluidTank(HbmFluids.PERFLUOROMETHYL, COOLANT_CAPACITY)
    };

    public long plasmaEnergy;
    public long plasmaEnergySync;
    public long power;
    /** Original client rotor animation: {@code rotor/prevRotor/rotorSpeed}. */
    public float rotor;
    public float prevRotor;
    public float rotorSpeed;
    public static final float ROTOR_ACCELERATION = 0.125F;
    private int syncTimer;
    private long lastSyncedPlasma = -1L;

    private boolean loaded = true;

    public FusionMhdtEntity(BlockPos pos, BlockState state) {
        super(FusionStage2Registration.FUSION_MHDT_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionMhdtEntity mhdt) {
        mhdt.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FusionMhdtEntity mhdt) {
        mhdt.tickClientAnimation();
    }

    /** Original client branch of {@code updateEntity}: rotor driven by synced plasma and coolant. */
    public void tickClientAnimation() {
        if (this.plasmaEnergy > 0 && isCool()) this.rotorSpeed += ROTOR_ACCELERATION;
        else this.rotorSpeed -= ROTOR_ACCELERATION;
        this.rotorSpeed = Math.max(0F, Math.min(this.hasMinimumPlasma() ? 15F : 10F, this.rotorSpeed));
        this.prevRotor = this.rotor;
        this.rotor += this.rotorSpeed;
        if (this.rotor >= 360F) {
            this.rotor -= 360F;
            this.prevRotor -= 360F;
        }
    }

    public boolean hasMinimumPlasma() {
        return this.plasmaEnergy >= MINIMUM_PLASMA;
    }

    /** {@code TileEntityFusionMHDT.updateEntity}, server side, minus the rotor and audio. */
    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        this.loaded = true;

        this.plasmaEnergySync = this.plasmaEnergy;

        if (this.isCool()) {
            this.power = (long) Math.floor(this.plasmaEnergy * PLASMA_EFFICIENCY);
            if (!this.hasMinimumPlasma()) this.power /= 2;
            this.tanks[0].setFill(this.tanks[0].getFill() - COOLANT_USE);
            this.tanks[1].setFill(this.tanks[1].getFill() + COOLANT_USE);
        }

        BlockPos node = FusionMachineBlock.rearNode(this.worldPosition, this.getBlockState());
        Direction dir = FusionMachineBlock.facing(this.getBlockState()).getOpposite();
        FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, node, dir);
        FusionNodes.addReceiver(server, FusionNodes.Kind.PLASMA, node, this);

        this.plasmaEnergy = 0L;
        this.setChanged();
        if (++this.syncTimer >= 150 || this.lastSyncedPlasma != this.plasmaEnergySync) {
            this.syncTimer = 0;
            this.lastSyncedPlasma = this.plasmaEnergySync;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    public boolean isCool() {
        return this.tanks[0].getFill() >= COOLANT_USE && this.tanks[1].getFill() + COOLANT_USE <= this.tanks[1].getMaxFill();
    }

    /// FUSION NETWORK ///

    @Override public boolean receivesFusionPower() { return true; }

    @Override
    public void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b) {
        this.plasmaEnergy = fusionPower;
    }

    /// ENERGY NETWORK ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return this.power; }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    /** {@code TileEntityFusionMHDT.canConnect(type, dir)}: cold coolant in, warm coolant out. */
    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        return type == HbmFluids.PERFLUOROMETHYL_COLD || type == HbmFluids.PERFLUOROMETHYL;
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
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putLong("syncPlasma", this.plasmaEnergySync);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        this.load(tag);
        this.plasmaEnergySync = tag.getLong("syncPlasma");
        this.plasmaEnergy = this.plasmaEnergySync;
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net,
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
