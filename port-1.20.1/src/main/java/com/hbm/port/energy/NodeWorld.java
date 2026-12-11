package com.hbm.port.energy;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;

/**
 * Port of {@code com.hbm.uninos.UniNodespace.UniNodeWorld}: the nodespace of a single dimension.
 * Nodes are keyed by position, so dimensions can never collide even when they share coordinates.
 */
public class NodeWorld {
    public final Map<BlockPos, PowerNode> nodes = new LinkedHashMap<>();
    /** Tick counter of this dimension, used for the periodic handler re-scan. */
    int ticks;

    /** Adds the node at all of its positions. */
    public void pushNode(PowerNode node) {
        this.nodes.put(node.pos, node);
    }

    /** Removes the node from all of its positions. */
    public void popNode(PowerNode node) {
        this.nodes.remove(node.pos);
    }

    public int size() {
        return this.nodes.size();
    }
}
