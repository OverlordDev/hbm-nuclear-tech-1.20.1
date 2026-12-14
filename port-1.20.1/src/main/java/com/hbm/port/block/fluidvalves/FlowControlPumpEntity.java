package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code FlowControlPump.TileEntityFlowControlPump}: the unidirectional, throttled and
 * prioritized fluid pump. All constants and rules are the original ones:
 *
 * <ul>
 *   <li>{@code bufferSize = 100}, tank capacity equals {@code bufferSize}, clamped 0..10,000;</li>
 *   <li>tank starts as {@code NONE} at pressure 0; the fluid identifier sets its type by right
 *       click (original chat message); pressure 0..5 and priority LOWEST..HIGHEST via the GUI or
 *       the control packet;</li>
 *   <li>in port = the two cells along the facing axis (dummy cells of the original
 *       {@code BlockDummyable}); out port = the cell in the {@code FACING} direction; the tank is
 *       provider-only on the out port and receiver-only on the in port
 *       ({@link #outView}/{@link #inView});</li>
 *   <li>{@code getReceiverSpeed}: 0 when redstone or {@code bufferMismatch()}, else 1,000,000,000;
 *       {@code getProviderSpeed}: 0 when redstone, else 1,000,000,000;</li>
 *   <li>{@code redstone}: powered at the core or either end cell;</li>
 *   <li>{@code useUpFluid}: drains the matching tank by the used amount and sets
 *       {@code isWorking = true}; the server tick resets {@code isWorking} after syncing;</li>
 *   <li>client rotor: speed +-1 per tick clamped 0..30, rotor advances by speed and wraps at 360;
 *       {@code topRail}/{@code bottomRail} are refreshed every 20 ticks from the blocks above and
 *       below;</li>
 *   <li>NBT: tank {@code t*}, priority byte {@code p}, {@code buffer}; sync adds
 *       {@code redstone}/{@code isWorking} like the original {@code serialize}.</li>
 * </ul>
 *
 * <p>The port's node scan subscribes {@link #inView} through the in part and {@link #outView}
 * through the out part ({@link FlowControlPumpPartEntity#getFluidCore()}), so the pump can never
 * receive through its output or provide through its input.</p>
 */
public class FlowControlPumpEntity extends BlockEntity implements IFluidStandardTransceiver {
    public static final int DEFAULT_BUFFER = 100;
    public static final int MIN_CAPACITY = 0;
    public static final int MAX_CAPACITY = 10_000;
    public static final long SPEED = 1_000_000_000L;
    public static final float ROTOR_ACCELERATION = 1F;
    public static final float MAX_ROTOR_SPEED = 30F;

    public int bufferSize = DEFAULT_BUFFER;
    public final HbmFluidTank tank;
    private final HbmFluidTank[] tanks;
    public ConnectionPriority priority = ConnectionPriority.NORMAL;
    public boolean redstone = false;

    public boolean topRail = false;
    public boolean bottomRail = true;
    public boolean isWorking = false;

    public float rotor;
    public float prevRotor;
    public float rotorSpeed;

    private boolean loaded = true;
    @Nullable private CompoundTag lastSynced;

    /** Receiver-only view subscribed by the in-port cell. */
    public final IFluidStandardReceiver inView = new IFluidStandardReceiver() {
        @Override public HbmFluidTank[] getReceivingTanks() { return FlowControlPumpEntity.this.tanks; }
        @Override public HbmFluidTank[] getAllTanks() { return FlowControlPumpEntity.this.tanks; }
        @Override public ConnectionPriority getFluidPriority() { return FlowControlPumpEntity.this.priority; }
        @Override public long getReceiverSpeed(HbmFluid type, int pressure) { return FlowControlPumpEntity.this.getReceiverSpeed(type, pressure); }
        @Override public boolean canConnect(HbmFluid type, Direction side) {
            return FlowControlPumpEntity.this.tankAccepts(type) && side == FlowControlPumpEntity.this.getOutDirection().getOpposite();
        }
        @Override public boolean isLoaded() { return FlowControlPumpEntity.this.isLoaded(); }
    };

    /** Provider-only view subscribed by the out-port cell. */
    public final IFluidStandardSender outView = new IFluidStandardSender() {
        @Override public HbmFluidTank[] getSendingTanks() { return FlowControlPumpEntity.this.tanks; }
        @Override public HbmFluidTank[] getAllTanks() { return FlowControlPumpEntity.this.tanks; }
        @Override public long getProviderSpeed(HbmFluid type, int pressure) { return FlowControlPumpEntity.this.getProviderSpeed(type, pressure); }
        @Override public void useUpFluid(HbmFluid type, int pressure, long amount) {
            FlowControlPumpEntity.this.useUpFluid(type, pressure, amount);
        }
        @Override public boolean canConnect(HbmFluid type, Direction side) {
            return FlowControlPumpEntity.this.tankAccepts(type) && side == FlowControlPumpEntity.this.getOutDirection();
        }
        @Override public boolean isLoaded() { return FlowControlPumpEntity.this.isLoaded(); }
    };

    public FlowControlPumpEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.FLOW_CONTROL_PUMP_ENTITY.get(), pos, state);
        this.tank = new HbmFluidTank(HbmFluids.NONE, DEFAULT_BUFFER);
        this.tanks = new HbmFluidTank[] {this.tank};
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FlowControlPumpEntity pump) {
        pump.tick();
    }

    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            this.clientTick();
            return;
        }
        this.loaded = true;
        // if the capacity were changed directly, any excess buffered fluid would be destroyed
        if (this.bufferMismatch()) {
            int nextBuffer = Math.max(this.tank.getFill(), this.bufferSize);
            this.tank.changeTankSize(nextBuffer);
        }
        Direction dir = this.getOutDirection();
        this.redstone = this.level.hasNeighborSignal(this.worldPosition)
                || this.level.hasNeighborSignal(this.worldPosition.relative(dir))
                || this.level.hasNeighborSignal(this.worldPosition.relative(dir.getOpposite()));
        this.sync();
        this.isWorking = false;
    }

    /** Client-side rotor animation and rail detection of the original {@code updateEntity}. */
    private void clientTick() {
        if (this.level.getGameTime() % 20 == 0) {
            this.topRail = !this.level.getBlockState(this.worldPosition.above()).isAir();
            this.bottomRail = !this.level.getBlockState(this.worldPosition.below()).isAir();
        }
        if (this.isWorking) this.rotorSpeed += ROTOR_ACCELERATION;
        else this.rotorSpeed -= ROTOR_ACCELERATION;
        this.rotorSpeed = Mth.clamp(this.rotorSpeed, 0F, MAX_ROTOR_SPEED);
        this.prevRotor = this.rotor;
        this.rotor += this.rotorSpeed;
        if (this.rotor >= 360F) {
            this.rotor -= 360F;
            this.prevRotor -= 360F;
        }
    }

    public Direction getOutDirection() {
        return this.getBlockState().getValue(FlowControlPumpBlock.FACING);
    }

    /** {@code getOutPort()}: node position = core + out direction (the original dummy cell). */
    public BlockPos outPortPos() {
        return this.worldPosition.relative(this.getOutDirection());
    }

    /** {@code getInPort()}: node position = core - out direction. */
    public BlockPos inPortPos() {
        return this.worldPosition.relative(this.getOutDirection().getOpposite());
    }

    public boolean bufferMismatch() {
        return this.bufferSize != this.tank.getMaxFill();
    }

    private boolean tankAccepts(@Nullable HbmFluid type) {
        return type != null && !type.isNone() && type == this.tank.getTankType();
    }

    /// FLUID NETWORK ///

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

    /** {@code TileEntityFlowControlPump.canConnect}: only the two axial sides. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        if (side == null) return false;
        Direction out = this.getOutDirection();
        return side == out || side == out.getOpposite();
    }

    /** Original override: consuming any positive amount from the matching tank marks it working. */
    @Override public void useUpFluid(HbmFluid type, int pressure, long amount) {
        if (amount > 0) {
            if (this.tank.getTankType() == type && this.tank.getPressure() == pressure) {
                int toRem = (int) Math.min(amount, this.tank.getFill());
                this.tank.setFill(this.tank.getFill() - toRem);
                amount -= toRem;
                this.isWorking = true;
            }
        }
    }

    @Override public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    /// CONTROL ///

    /** {@code receiveControl}: capacity 0..10,000, pressure 0..5, priority ordinal. */
    public void receiveControl(CompoundTag data) {
        if (data.contains("capacity")) {
            this.bufferSize = Mth.clamp(data.getInt("capacity"), MIN_CAPACITY, MAX_CAPACITY);
        }
        if (data.contains("pressure")) {
            this.tank.withPressure(Mth.clamp((int) data.getByte("pressure"), 0, 5));
        }
        if (data.contains("priority")) {
            this.priority = FluidPumpEntity.priorityFromIndex(data.getByte("priority"));
        }
        this.setChanged();
    }

    /// NBT AND SYNC ///

    private CompoundTag syncTag() {
        CompoundTag tag = new CompoundTag();
        this.tank.writeToNBT(tag, "t");
        tag.putByte("p", (byte) this.priority.ordinal());
        tag.putInt("buffer", this.bufferSize);
        tag.putBoolean("redstone", this.redstone);
        tag.putBoolean("isWorking", this.isWorking);
        return tag;
    }

    private void sync() {
        if (this.level == null) return;
        CompoundTag current = this.syncTag();
        if (!current.equals(this.lastSynced) || this.level.getGameTime() % 20 == 0) {
            this.lastSynced = current;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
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
        this.priority = FluidPumpEntity.priorityFromIndex(tag.getByte("p"));
        this.bufferSize = tag.getInt("buffer");
        if (tag.contains("redstone")) this.redstone = tag.getBoolean("redstone");
        if (tag.contains("isWorking")) this.isWorking = tag.getBoolean("isWorking");
    }

    @Override public CompoundTag getUpdateTag() {
        return this.syncTag();
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.tank.readFromNBT(tag, "t");
        this.priority = FluidPumpEntity.priorityFromIndex(tag.getByte("p"));
        this.bufferSize = tag.getInt("buffer");
        this.redstone = tag.getBoolean("redstone");
        this.isWorking = tag.getBoolean("isWorking");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
}
