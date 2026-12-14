package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code FluidPump.TileEntityFluidPump} (the deprecated {@code fluid_pump}, named
 * "Flow Control Pump"): single 100 mB buffer tank, priority NORMAL, 1,000,000,000 mB/t provider and
 * receiver speed, redstone disables both speeds, capacity clamped to 0..10,000 and pressure to
 * 0..5 by the control packet. All values are the original ones.
 *
 * <p>The original builds one {@code TilePort} on the pump's own block with connections to the two
 * blocks along its facing axis, so the pump's node bridges both sides into one network and the pump
 * itself is a provider and receiver on that network. The port node does the same with a
 * {@link FluidNode} whose connections are the two facing neighbours plus a direction-less self
 * entry ({@code (pos, null)}); the nodespace scan subscribes the pump itself through that entry
 * ({@link #canConnect} accepts {@code side == null}). Redstone only zeroes the pump's own speeds,
 * exactly like the original, so a powered pump still bridges its network.</p>
 */
public class FluidPumpEntity extends BlockEntity implements IFluidStandardTransceiver {
    public static final int DEFAULT_BUFFER = 100;
    public static final int MIN_CAPACITY = 0;
    public static final int MAX_CAPACITY = 10_000;
    public static final long SPEED = 1_000_000_000L;

    public int bufferSize = DEFAULT_BUFFER;
    public final HbmFluidTank tank;
    private final HbmFluidTank[] tanks;
    public ConnectionPriority priority = ConnectionPriority.NORMAL;
    public boolean redstone = false;

    @Nullable private FluidNode node;
    private HbmFluid nodeFluid = HbmFluids.NONE;
    private boolean loaded = true;
    @Nullable private CompoundTag lastSynced;

    public FluidPumpEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.FLUID_PUMP_ENTITY.get(), pos, state);
        this.tank = new HbmFluidTank(HbmFluids.NONE, DEFAULT_BUFFER);
        this.tanks = new HbmFluidTank[] {this.tank};
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidPumpEntity pump) {
        if (level instanceof ServerLevel serverLevel) pump.tick(serverLevel);
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(FluidPumpBlock.FACING);
    }

    /** {@code updateEntity}, server side. */
    public void tick(ServerLevel level) {
        this.loaded = true;
        this.ensureNode(level);
        // if the capacity were changed directly, any excess buffered fluid would be destroyed
        if (this.bufferMismatch()) {
            int nextBuffer = Math.max(this.tank.getFill(), this.bufferSize);
            this.tank.changeTankSize(nextBuffer);
        }
        this.redstone = level.hasNeighborSignal(this.worldPosition);
        this.sync(level);
    }

    /** Port of the original {@code TilePort} node at the pump position. */
    private void ensureNode(ServerLevel level) {
        HbmFluid tankType = this.tank.getTankType();
        if (tankType.isNone()) {
            this.destroyNode(level);
            return;
        }
        if (this.node != null && !this.node.expired && this.node.fluid == tankType) return;
        this.destroyNode(level);
        Direction facing = this.getFacing();
        FluidNode.Connection[] connections = new FluidNode.Connection[] {
                new FluidNode.Connection(this.worldPosition.relative(facing), facing),
                new FluidNode.Connection(this.worldPosition.relative(facing.getOpposite()), facing.getOpposite()),
                new FluidNode.Connection(this.worldPosition, null)
        };
        this.node = new FluidNode(tankType, new BlockPos[] {this.worldPosition}, connections);
        this.nodeFluid = tankType;
        FluidNodespace.createNode(level, this.node);
    }

    private void destroyNode(ServerLevel level) {
        FluidNode current = this.node;
        this.node = null;
        if (current != null) FluidNodespace.destroyNode(level, current);
        else if (!this.nodeFluid.isNone()) FluidNodespace.destroyNode(level, this.worldPosition, this.nodeFluid);
        this.nodeFluid = HbmFluids.NONE;
    }

    @Nullable public FluidNode getNode() {
        return this.node;
    }

    public boolean bufferMismatch() {
        return this.bufferSize != this.tank.getMaxFill();
    }

    @Override public HbmFluidTank[] getAllTanks() {
        return this.tanks;
    }

    @Override public HbmFluidTank[] getSendingTanks() {
        return this.tanks;
    }

    @Override public HbmFluidTank[] getReceivingTanks() {
        return this.tanks;
    }

    @Override public ConnectionPriority getFluidPriority() {
        return this.priority;
    }

    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        return this.redstone || this.bufferMismatch() ? 0L : SPEED;
    }

    @Override public long getProviderSpeed(HbmFluid type, int pressure) {
        return this.redstone ? 0L : SPEED;
    }

    /**
     * The port node only exists for the tank's fluid, so only that fluid connects; the accepted
     * faces are the two along the facing axis and {@code null} for the node's self subscription.
     */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        if (type == null || type.isNone() || type != this.tank.getTankType()) return false;
        if (side == null) return true;
        Direction facing = this.getFacing();
        return side == facing || side == facing.getOpposite();
    }

    @Override public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    /** {@code receiveControl}: capacity 0..10,000, pressure 0..5, priority ordinal. */
    public void receiveControl(CompoundTag data) {
        if (data.contains("capacity")) {
            this.bufferSize = Mth.clamp(data.getInt("capacity"), MIN_CAPACITY, MAX_CAPACITY);
        }
        if (data.contains("pressure")) {
            this.tank.withPressure(Mth.clamp((int) data.getByte("pressure"), 0, 5));
        }
        if (data.contains("priority")) {
            this.priority = priorityFromIndex(data.getByte("priority"));
        }
        this.setChanged();
    }

    /** {@code EnumUtil.grabEnumSafely}: {@code abs(index % length)}. */
    public static ConnectionPriority priorityFromIndex(int index) {
        ConnectionPriority[] values = ConnectionPriority.values();
        return values[Math.abs(index % values.length)];
    }

    @Override public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) this.destroyNode(serverLevel);
        super.setRemoved();
    }

    /// NBT AND SYNC ///

    private CompoundTag syncTag() {
        CompoundTag tag = new CompoundTag();
        this.tank.writeToNBT(tag, "t");
        tag.putByte("p", (byte) this.priority.ordinal());
        tag.putInt("buffer", this.bufferSize);
        tag.putBoolean("redstone", this.redstone);
        return tag;
    }

    private void sync(ServerLevel level) {
        CompoundTag current = this.syncTag();
        if (!current.equals(this.lastSynced) || level.getGameTime() % 20 == 0) {
            this.lastSynced = current;
            level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tank.writeToNBT(tag, "t");
        tag.putByte("p", (byte) this.priority.ordinal());
        tag.putInt("buffer", this.bufferSize);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tank.readFromNBT(tag, "t");
        this.priority = priorityFromIndex(tag.getByte("p"));
        this.bufferSize = tag.getInt("buffer");
        if (tag.contains("redstone")) this.redstone = tag.getBoolean("redstone");
    }

    @Override public CompoundTag getUpdateTag() {
        return this.syncTag();
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.tank.readFromNBT(tag, "t");
        this.priority = priorityFromIndex(tag.getByte("p"));
        this.bufferSize = tag.getInt("buffer");
        this.redstone = tag.getBoolean("redstone");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
}
