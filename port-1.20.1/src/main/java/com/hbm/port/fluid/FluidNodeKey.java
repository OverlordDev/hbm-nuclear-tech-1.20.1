package com.hbm.port.fluid;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.Objects;
import net.minecraft.core.BlockPos;

/**
 * Port of the original {@code Pair<BlockPos, INetworkProvider>} nodespace key: a node is addressed
 * by its position and its fluid type. The fluid is part of the key, so two ducts of different
 * fluids may share a block position in the nodespace without ever seeing each other.
 */
public record FluidNodeKey(BlockPos pos, HbmFluid fluid) {
    public FluidNodeKey {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(fluid, "fluid");
        pos = pos.immutable();
    }
}
