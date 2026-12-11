package com.hbm.port.fluid;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;

/**
 * Port of {@code UniNodespace.UniNodeWorld} for one dimension: nodes are stored at every position
 * they occupy, keyed by position and fluid type (the original keyed by position and network
 * provider, which is the same thing).
 */
public class FluidNodeWorld {
    public final Map<FluidNodeKey, FluidNode> nodes = new LinkedHashMap<>();
    /** Tick counter of this dimension, used for the periodic handler re-scan. */
    int ticks;

    public void pushNode(FluidNode node) {
        for (BlockPos pos : node.positions) this.nodes.put(new FluidNodeKey(pos, node.fluid), node);
    }

    public void popNode(FluidNode node) {
        for (BlockPos pos : node.positions) this.nodes.remove(new FluidNodeKey(pos, node.fluid));
    }

    public int size() {
        return this.nodes.size();
    }
}
