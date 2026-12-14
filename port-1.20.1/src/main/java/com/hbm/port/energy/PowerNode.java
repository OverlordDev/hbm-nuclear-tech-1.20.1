package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyHandler;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of {@code com.hbm.uninos.GenNode} plus the power-specific bits of
 * {@code api.hbm.energymk2.Nodespace.PowerNode}. A node is the "soul" of a cable: it lives in
 * nodespace (a per-dimension position map) independent of whether its chunk is loaded.
 *
 * <p>{@link #connections} holds the directions in which this node may connect. Cables use all
 * six, exactly like {@code IEnergyConductorMK2.createNode()}. Note that a node's net is allowed
 * to be null for the first tick between creation and the nodespace pass; always use
 * {@link #hasValidNet()} instead of a null check.</p>
 */
public class PowerNode {
    public final BlockPos pos;
    public final Direction[] connections;
    /** Reciprocal, non-adjacent wire links and optional machine port owned by this node. */
    public Set<BlockPos> wireLinks = Set.of();
    public IEnergyHandler port;
    public PowerNet net;
    public boolean expired;
    public boolean recentlyChanged = true;

    public PowerNode(BlockPos pos) {
        this(pos, Direction.values());
    }

    public PowerNode(BlockPos pos, Direction... connections) {
        this.pos = pos.immutable();
        this.connections = connections;
    }

    /** {@code GenNode.hasValidNet()}: the net exists and has not been invalidated. */
    public boolean hasValidNet() {
        return this.net != null && UniNodespace.isActiveNet(this.net);
    }

    /** {@code GenNode.setNet(net)}: also flags the node for a re-check on the next nodespace pass. */
    public PowerNode setNet(PowerNet net) {
        this.net = net;
        this.recentlyChanged = true;
        return this;
    }
}
