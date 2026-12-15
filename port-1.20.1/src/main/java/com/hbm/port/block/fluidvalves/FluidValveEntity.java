package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidPipe;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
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
 * Port of {@code TileEntityFluidValve} (shared by {@code fluid_valve} and {@code fluid_switch}):
 * a typed duct that only exists in the nodespace while its block state is open.
 *
 * <p>{@code shouldCreateNode()} becomes {@link #isOpen()}: while closed the node is destroyed and
 * the block is a complete break in the pipe. {@code updateState()} clears the cached state and
 * destroys the node when the valve closed, exactly like the original; the next server tick creates
 * the node again once the valve is open (or immediately on the next nodespace pass).</p>
 */
public class FluidValveEntity extends BlockEntity implements IFluidPipe, IFluidCopiable{
    public static final String NBT_TYPE = "type";

    private HbmFluid type = HbmFluids.NONE;
    private HbmFluid lastType = HbmFluids.NONE;
    @Nullable private FluidNode node;
    private boolean loaded = true;

    public FluidValveEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.FLUID_VALVE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidValveEntity valve) {
        if (level instanceof ServerLevel serverLevel) valve.tick(serverLevel);
    }

    public boolean isOpen() {
        return this.getBlockState().hasProperty(FluidValves.OPEN) && this.getBlockState().getValue(FluidValves.OPEN);
    }

    /** {@code TileEntityPipeBaseNT.updateEntity}, gated by the open state. */
    public void tick(ServerLevel level) {
        this.loaded = true;
        if (!this.isOpen() || this.type.isNone()) {
            this.destroyNode(level);
            return;
        }
        if (this.node == null || this.node.expired || this.node.fluid != this.type) {
            FluidNode existing = FluidNodespace.getNode(level, this.worldPosition, this.type);
            if (existing == null || existing.expired) {
                existing = new FluidNode(this.type, this.worldPosition);
                FluidNodespace.createNode(level, existing);
            }
            this.node = existing;
        }
    }

    /** {@code TileEntityFluidValve.updateState}: closing destroys the node immediately. */
    public void updateState() {
        if (this.level instanceof ServerLevel serverLevel && !this.isOpen() && this.node != null) {
            FluidNode current = this.node;
            this.node = null;
            FluidNodespace.destroyNode(serverLevel, current);
        }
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
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.type = HbmFluids.fromId(tag.getInt(NBT_TYPE));
        this.onTypeSynced();
    }

    @Override public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }
}
