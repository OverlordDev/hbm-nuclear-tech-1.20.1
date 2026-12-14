package com.hbm.port.fluid;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of {@code com.hbm.uninos.GenNode} + {@code api.hbm.fluidmk2.FluidNode}.
 *
 * <p>Unlike {@code PowerNode}, a fluid node may occupy several positions (the original passes
 * {@code BlockPos...} to the constructor; multi-block pipes use that). Every connection is a
 * {@code DirPos}: the target position plus the direction from the node towards it. The mutual
 * connection check requires the neighbour to offer the opposite direction, exactly like the
 * original, so nodes cannot connect diagonally or through a third block.</p>
 *
 * <p>The net may be null for the first tick between node creation and the nodespace pass; always
 * use {@link #hasValidNet()}.</p>
 */
public class FluidNode {
    /**
     * Port of {@code DirPos}: the node position this connection leads to and its direction.
     * {@code dir == null} is the port of {@code ForgeDirection.UNKNOWN}: the direction-less link
     * used by pipe anchors (own position, linked anchor positions) and by the legacy fluid pump's
     * self subscription. Two null-direction connections link when their targets are equal.
     */
    public record Connection(BlockPos target, @Nullable Direction dir) {
        public Connection {
            target = target.immutable();
        }
    }

    public final HbmFluid fluid;
    public final BlockPos[] positions;
    public final Connection[] connections;
    public FluidNet net;
    public boolean expired;
    public boolean recentlyChanged = true;

    public FluidNode(HbmFluid fluid, BlockPos... positions) {
        this(fluid, positions, standardConnections(positions));
    }

    public FluidNode(HbmFluid fluid, BlockPos[] positions, Connection[] connections) {
        this.fluid = fluid;
        this.positions = positions;
        this.connections = connections;
    }

    /** {@code GenNode.setStandardConnections}: all six neighbours of every occupied position. */
    public static Connection[] standardConnections(BlockPos... positions) {
        List<Connection> result = new ArrayList<>(positions.length * 6);
        for (BlockPos pos : positions) {
            for (Direction dir : Direction.values()) result.add(new Connection(pos.relative(dir), dir));
        }
        return result.toArray(new Connection[0]);
    }

    public boolean occupies(BlockPos pos) {
        for (BlockPos position : this.positions) if (position.equals(pos)) return true;
        return false;
    }

    /** {@code GenNode.hasValidNet()}. */
    public boolean hasValidNet() {
        return this.net != null && FluidNodespace.isActiveNet(this.net);
    }

    /** {@code GenNode.setNet(net)}: also flags the node for a re-check on the next nodespace pass. */
    public FluidNode setNet(FluidNet net) {
        this.net = net;
        this.recentlyChanged = true;
        return this;
    }
}
