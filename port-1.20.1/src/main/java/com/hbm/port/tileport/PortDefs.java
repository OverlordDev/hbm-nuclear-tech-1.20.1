package com.hbm.port.tileport;

import com.hbm.port.api.tile.PortDef;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Shared adapter from the port's per-machine layout port tables (one entry per connection, as
 * {@code pos + side} pairs) to the original {@code TilePort} shape: one {@link PortDef} per cell
 * holding every direction that cell offers, in declaration order.
 */
public final class PortDefs {

    private PortDefs() { }

    /** Groups connection entries by cell into one def per cell, preserving declaration order. */
    public static <P> PortDef[] groupByCell(List<P> ports, Function<P, BlockPos> pos, Function<P, Direction> side) {
        Map<BlockPos, List<Direction>> byCell = new LinkedHashMap<>();
        for (P port : ports) {
            byCell.computeIfAbsent(pos.apply(port), cell -> new ArrayList<>()).add(side.apply(port));
        }
        PortDef[] defs = new PortDef[byCell.size()];
        int i = 0;
        for (Map.Entry<BlockPos, List<Direction>> entry : byCell.entrySet()) {
            defs[i++] = PortDef.make(entry.getKey(), entry.getValue().toArray(new Direction[0]));
        }
        return defs;
    }
}
