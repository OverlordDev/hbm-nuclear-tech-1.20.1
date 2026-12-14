package com.hbm.port.block.fluidvalves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityPneumaticPipeAnchor}. The pneumatic tube network itself is not ported
 * yet (no {@code IPneumaticConnector} / {@code PneumaticNetworkProvider} in the port), so this
 * entity keeps everything that exists without it: the {@code PNEUMATIC} network type used by the
 * anchor link rules, the persisted linked-anchor list, the attachment-side check
 * ({@code canConnectPneumatic(dir) == oppositeDir == dir}) and link/disconnect bookkeeping.
 */
public class PneumoPipeAnchorEntity extends PipeAnchorEntity {
    public PneumoPipeAnchorEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.PIPE_ANCHOR_PNEUMATIC_ENTITY.get(), pos, state);
    }

    @Override public NetworkType networkType() {
        return NetworkType.PNEUMATIC;
    }

    @Override protected void addNodeConnection(BlockPos pos) { }

    @Override protected void destroyNode(BlockPos pos) { }

    @Override protected void disconnectLink(BlockPos peerPos) {
        this.connected.remove(peerPos);
        this.sync();
    }

    /** {@code TileEntityPneumaticPipeAnchor.canConnectPneumatic}. */
    public boolean canConnectPneumatic(Direction dir) {
        return dir == this.getAttachmentDirection();
    }
}
