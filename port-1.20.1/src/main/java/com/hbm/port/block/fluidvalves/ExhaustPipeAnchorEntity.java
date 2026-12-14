package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityPipeExhaustAnchor}: three parallel nodes, one for each of
 * {@code SMOKE}, {@code SMOKE_LEADED} and {@code SMOKE_POISON}, with the anchor connections of
 * {@code TileEntityPipelineBase} (own position, attachment side, linked anchors). It only accepts
 * those three smoke fluids on the attachment side.
 */
public class ExhaustPipeAnchorEntity extends PipeAnchorEntity {
    public static final HbmFluid[] SMOKES = {HbmFluids.SMOKE, HbmFluids.SMOKE_LEADED, HbmFluids.SMOKE_POISON};

    private final FluidNode[] nodes = new FluidNode[SMOKES.length];
    private boolean loaded = true;

    public ExhaustPipeAnchorEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.PIPE_ANCHOR_EXHAUST_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ExhaustPipeAnchorEntity anchor) {
        if (level instanceof ServerLevel serverLevel) anchor.tick(serverLevel);
    }

    @Override public NetworkType networkType() {
        return NetworkType.EXHAUST;
    }

    public void tick(ServerLevel level) {
        this.loaded = true;
        for (int i = 0; i < SMOKES.length; i++) {
            if (this.nodes[i] != null && !this.nodes[i].expired && this.nodes[i].fluid == SMOKES[i]) continue;
            this.nodes[i] = new FluidNode(SMOKES[i], new BlockPos[] {this.worldPosition}, this.buildConnections());
            FluidNodespace.createNode(level, this.nodes[i]);
        }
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
        // FluidNode connections are immutable arrays: rebuild all three nodes with the new link.
        if (this.level instanceof ServerLevel serverLevel) {
            boolean hadNodes = false;
            for (int i = 0; i < SMOKES.length; i++) {
                FluidNode node = this.nodes[i];
                this.nodes[i] = null;
                if (node != null && !node.expired) {
                    hadNodes = true;
                    FluidNodespace.destroyNode(serverLevel, node);
                }
            }
            if (hadNodes) this.tick(serverLevel);
        }
    }

    @Override protected void destroyNode(BlockPos pos) {
        for (int i = 0; i < SMOKES.length; i++) {
            FluidNode current = this.nodes[i];
            this.nodes[i] = null;
            if (this.level instanceof ServerLevel serverLevel) {
                if (current != null) FluidNodespace.destroyNode(serverLevel, current);
                else FluidNodespace.destroyNode(serverLevel, pos, SMOKES[i]);
            }
        }
    }

    @Override protected void disconnectLink(BlockPos peerPos) {
        this.connected.remove(peerPos);
        this.destroyNode(this.worldPosition);
        this.sync();
    }

    public static boolean isSmoke(@Nullable HbmFluid type) {
        return type == HbmFluids.SMOKE || type == HbmFluids.SMOKE_LEADED || type == HbmFluids.SMOKE_POISON;
    }

    /** {@code TileEntityPipeExhaustAnchor.canConnect}: attachment side and one of the smokes. */
    public boolean canConnect(HbmFluid type, Direction dir) {
        return dir == this.getAttachmentDirection() && isSmoke(type);
    }

    @Nullable public FluidNode getNode(int index) {
        return this.nodes[index];
    }

    /** {@code TileEntityPipeExhaustAnchor.smokes}. */
    public static HbmFluid[] smokes() {
        return Arrays.copyOf(SMOKES, SMOKES.length);
    }

    public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }
}
