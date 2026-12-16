package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidPipe;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.ROR;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.sound.HbmSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFluidCounterValve}: a switchable fluid valve that accumulates the
 * network's {@code fluidTracker} into a long counter. Exact rules from the original:
 *
 * <ul>
 *   <li>{@code counter} and {@code lastCounterUpdate = -1} are the only persisted state
 *       (NBT key {@code counter});</li>
 *   <li>{@code hasPendingCounterUpdate()}: node present, net present, type not NONE and
 *       {@code lastCounterUpdate != totalWorldTime};</li>
 *   <li>{@code updateCounter()}: adds {@code node.net.fluidTracker} once per world tick;</li>
 *   <li>{@code getCurrentCounter()}: pending update included without committing it;</li>
 *   <li>{@code updateState()}: closing the valve first commits a pending counter update, then
 *       destroys the node;</li>
 *   <li>{@code setState(int)}: sets open/closed, plays {@code hbm:block.reactorStart} at 1.0, then
 *       calls {@code updateState()}.</li>
 * </ul>
 *
 * <p>The original exposes state/counter/reset through OpenComputers and Redstone-over-Radio. The
 * port has neither, so {@code setState}, {@code getState}, {@code resetCounter} and
 * {@code getCurrentCounter} are public API and {@link FluidCounterValveBlock} adds a documented
 * plain-right-click toggle that calls {@code setState} (no original value is changed).</p>
 */
public class FluidCounterValveEntity extends BlockEntity implements IFluidPipe, IFluidCopiable, RadioEndpoint.Provider, RadioEndpoint.Interactive, ComputerPeripheral {
    public static final String NBT_TYPE = "type";
    public static final String NBT_COUNTER = "counter";

    private HbmFluid type = HbmFluids.NONE;
    private HbmFluid lastType = HbmFluids.NONE;
    @Nullable private FluidNode node;
    private long counter;
    private long lastCounterUpdate = -1L;
    private boolean loaded = true;

    public FluidCounterValveEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.FLUID_COUNTER_VALVE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidCounterValveEntity valve) {
        if (level instanceof ServerLevel serverLevel) valve.tick(serverLevel);
    }

    public boolean isOpen() {
        return this.getBlockState().hasProperty(FluidValves.OPEN) && this.getBlockState().getValue(FluidValves.OPEN);
    }

    /** {@code updateEntity}: node handling first, then {@code updateCounter()}. */
    public void tick(ServerLevel level) {
        this.loaded = true;
        if (this.isOpen() && !this.type.isNone()) {
            if (this.node == null || this.node.expired || this.node.fluid != this.type) {
                FluidNode existing = FluidNodespace.getNode(level, this.worldPosition, this.type);
                if (existing == null || existing.expired) {
                    existing = new FluidNode(this.type, this.worldPosition);
                    FluidNodespace.createNode(level, existing);
                }
                this.node = existing;
            }
        } else {
            this.destroyNode(level);
        }
        this.updateCounter();
    }

    public void updateCounter() {
        if (this.hasPendingCounterUpdate()) {
            this.counter += this.node.net.fluidTracker;
            this.lastCounterUpdate = this.level.getGameTime();
            this.setChanged();
        }
    }

    public long getCurrentCounter() {
        if (this.hasPendingCounterUpdate()) return this.counter + this.node.net.fluidTracker;
        return this.counter;
    }

    public boolean hasPendingCounterUpdate() {
        return this.node != null && this.node.net != null && !this.type.isNone()
                && this.level != null && this.lastCounterUpdate != this.level.getGameTime();
    }

    /** {@code updateState()}: commit the pending tracker once, then disconnect when closed. */
    public void updateState() {
        if (this.level instanceof ServerLevel serverLevel && !this.isOpen() && this.node != null) {
            this.updateCounter();
            FluidNode current = this.node;
            this.node = null;
            FluidNodespace.destroyNode(serverLevel, current);
        }
    }

    public int getState() {
        return this.isOpen() ? 1 : 0;
    }

    /** {@code setState(int)} (OpenComputers / ROR callback and the port's toggle). */
    public void setState(int state) {
        if (this.level == null) return;
        boolean open = state == 1;
        this.level.setBlock(this.worldPosition, this.getBlockState().setValue(FluidValves.OPEN, open), 2);
        HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(),
                "block.reactorStart", 1.0F, 1.0F);
        this.updateState();
    }

    public long getCounter() {
        return this.counter;
    }

    /** {@code resetCounter()} (OpenComputers / ROR function): commits pending then zeroes. */
    public void resetCounter() {
        this.updateCounter();
        this.counter = 0L;
        this.setChanged();
    }

    /* Original IRORValueProvider / IRORInteractive surface of TileEntityFluidCounterValve. */

    public String[] getFunctionInfo() {
        return new String[]{"VAL:value", "VAL:state", "FUN:reset", "FUN:setstate!state"};
    }

    @Override
    public String provideRORValue(String name) {
        if ("VAL:value".equals(name)) return String.valueOf(getCurrentCounter());
        if ("VAL:state".equals(name)) return String.valueOf(getState());
        return null;
    }

    @Override
    public void runRORFunction(String name, String[] params) {
        if ("FUN:reset".equals(name)) {
            resetCounter();
        } else if ("FUN:setstate".equals(name) && params.length > 0) {
            setState(ROR.parseInt(params[0], 0, 1));
        }
    }

    /* ComputerPeripheral: exact original OC callbacks (ntm_fluid_counter_valve). */

    @Override public String componentName() { return "ntm_fluid_counter_valve"; }

    @Override public String[] methods() {
        return new String[]{"getFluid", "getCounter", "resetCounter", "getState", "setState"};
    }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        return switch (method) {
            case "getFluid" -> new Object[]{this.type.getName()};
            case "getCounter" -> new Object[]{this.counter};
            case "resetCounter" -> { resetCounter(); yield new Object[0]; }
            case "getState" -> new Object[]{getState()};
            case "setState" -> {
                int state = args.checkInteger(0);
                if (state != 0 && state != 1) throw new IllegalArgumentException();
                setState(state);
                yield new Object[0];
            }
            default -> throw new NoSuchMethodException(method);
        };
    }

    @Override public HbmFluid getFluidType() {
        return this.type;
    }

    @Override public void setFluidType(HbmFluid type) {
        HbmFluid next = type == null ? HbmFluids.NONE : type;
        HbmFluid previous = this.type;
        this.type = next;
        this.setChanged();
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
            FluidNode current = this.node;
            this.node = null;
            if (current != null) FluidNodespace.destroyNode(serverLevel, current);
            else FluidNodespace.destroyNode(serverLevel, this.worldPosition, previous);
        }
        if (this.level != null && this.level.isClientSide) this.onTypeSynced();
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && this.isOpen() && !this.type.isNone() && type == this.type;
    }

    /// COPY TOOL ///

    /** Inherited {@code TileEntityPipeBaseNT.getFluidIDToCopy}. */
    @Override public int[] getFluidIDToCopy() { return new int[]{this.type.getId()}; }

    /** Inherited {@code TileEntityPipeBaseNT.pasteSettings}. */
    @Override public void pasteSettings(CompoundTag nbt, int index, Level level,
            @Nullable net.minecraft.world.entity.player.Player player, BlockPos pos) {
        FluidValves.pastePipeType(level, pos, player, nbt, index, this);
    }

    @Nullable public FluidNode getNode() {
        return this.node;
    }

    private void destroyNode(ServerLevel level) {
        FluidNode current = this.node;
        this.node = null;
        if (current != null) FluidNodespace.destroyNode(level, current);
        else FluidNodespace.destroyNode(level, this.worldPosition, this.type);
    }

    @Override public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) this.destroyNode(serverLevel);
        super.setRemoved();
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    public void onTypeSynced() {
        if (this.level != null && this.level.isClientSide && this.lastType != this.type) {
            this.lastType = this.type;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    /// NBT AND SYNC ///

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(NBT_TYPE, this.type.getId());
        tag.putLong(NBT_COUNTER, this.counter);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.type = HbmFluids.fromId(tag.getInt(NBT_TYPE));
        this.counter = tag.getLong(NBT_COUNTER);
        this.onTypeSynced();
    }

    /** {@code deserialize}: the client clamps the synced counter to non-negative. */
    @Override public void handleUpdateTag(CompoundTag tag) {
        this.load(tag);
        this.counter = Math.max(this.counter, 0L);
    }

    @Override public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }
}
