package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidPipe;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFluidPipeAnchor}: one typed fluid node at the anchor position with
 * three kinds of connections, exactly like the original {@code initNode}:
 *
 * <ul>
 *   <li>{@code (pos, UNKNOWN)} - the direction-less own-position connection (port: {@code null});</li>
 *   <li>{@code (pos + oppositeDir, oppositeDir)} - the block the anchor is attached to;</li>
 *   <li>{@code (linkedPos, UNKNOWN)} for every linked anchor in {@code connected}.</li>
 * </ul>
 *
 * <p>Two anchors link when their fluid types match; an anchor with {@code NONE} adopts the other
 * anchor's type (original {@code canConnect(TileEntityPipelineBase)}). {@code NONE} creates no
 * node, following the port's {@code FluidDuctEntity} convention.</p>
 */
public class FluidPipeAnchorEntity extends PipeAnchorEntity implements IFluidPipe, IFluidCopiable{
    public static final String NBT_TYPE = "type";

    private HbmFluid type = HbmFluids.NONE;
    @Nullable private FluidNode node;
    private boolean loaded = true;

    public FluidPipeAnchorEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.PIPE_ANCHOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidPipeAnchorEntity anchor) {
        if (level instanceof ServerLevel serverLevel) anchor.tick(serverLevel);
    }

    @Override public NetworkType networkType() {
        return NetworkType.FLUID;
    }

    public void tick(ServerLevel level) {
        this.loaded = true;
        if (this.type.isNone()) {
            this.destroyNode(this.worldPosition);
            return;
        }
        if (this.node != null && !this.node.expired && this.node.fluid == this.type) return;
        this.node = new FluidNode(this.type, new BlockPos[] {this.worldPosition}, this.buildConnections());
        FluidNodespace.createNode(level, this.node);
    }

    private FluidNode.Connection[] buildConnections() {
        List<FluidNode.Connection> connections = new ArrayList<>();
        connections.add(new FluidNode.Connection(this.worldPosition, null));
        Direction dir = this.getAttachmentDirection();
        connections.add(new FluidNode.Connection(this.worldPosition.relative(dir), dir));
        for (BlockPos pos : this.connected) connections.add(new FluidNode.Connection(pos, null));
        return connections.toArray(new FluidNode.Connection[0]);
    }

    @Override protected void addNodeConnection(BlockPos pos) {
        // FluidNode connections are immutable arrays, so the node is rebuilt with the new link.
        if (this.level instanceof ServerLevel serverLevel && this.node != null && !this.node.expired) {
            FluidNode current = this.node;
            this.node = null;
            FluidNodespace.destroyNode(serverLevel, current);
            this.tick(serverLevel);
        }
    }

    @Override protected void destroyNode(BlockPos pos) {
        FluidNode current = this.node;
        this.node = null;
        if (this.level instanceof ServerLevel serverLevel) {
            if (current != null) FluidNodespace.destroyNode(serverLevel, current);
            else if (!this.type.isNone()) FluidNodespace.destroyNode(serverLevel, pos, this.type);
        }
    }

    @Override protected void disconnectLink(BlockPos peerPos) {
        this.connected.remove(peerPos);
        this.destroyNode(this.worldPosition);
        this.sync();
    }

    @Override public HbmFluid getFluidType() {
        return this.type;
    }

    @Override public void setFluidType(HbmFluid type) {
        HbmFluid next = type == null ? HbmFluids.NONE : type;
        HbmFluid previous = this.type;
        FluidNode current = this.node;
        this.node = null;
        if (this.level instanceof ServerLevel serverLevel) {
            if (current != null) FluidNodespace.destroyNode(serverLevel, current);
            else if (!previous.isNone()) FluidNodespace.destroyNode(serverLevel, this.worldPosition, previous);
        }
        this.type = next;
        this.setChanged();
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** {@code TileEntityFluidPipeAnchor.canConnect}: attachment side and matching fluid only. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side == this.getAttachmentDirection() && type == this.type;
    }

    /// COPY TOOL ///

    /** Original {@code getFluidIDToCopy}. */
    @Override public int[] getFluidIDToCopy() { return new int[]{this.type.getId()}; }

    /** Original {@code pasteSettings} (linked anchors follow the recursion). */
    @Override public void pasteSettings(CompoundTag nbt, int index, Level level,
            @Nullable net.minecraft.world.entity.player.Player player, BlockPos pos) {
        FluidValves.pastePipeType(level, pos, player, nbt, index, this);
    }

    /** {@code TileEntityFluidPipeAnchor.canConnect(TileEntityPipelineBase)}. */
    @Override protected int canConnectAnchor(PipeAnchorEntity other) {
        if (!(other instanceof FluidPipeAnchorEntity pipe)) return 1;
        // connect with NONE type anchors
        if (this.type.isNone() && pipe.type != this.type) this.setFluidType(pipe.type);
        if (pipe.type.isNone() && this.type != pipe.type) pipe.setFluidType(this.type);
        if (this.type != pipe.type) return 4;
        return 0;
    }

    @Nullable public FluidNode getNode() {
        return this.node;
    }

    public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(NBT_TYPE, this.type.getId());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.type = HbmFluids.fromId(tag.getInt(NBT_TYPE));
    }
}
