package com.hbm.port.api.tile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of {@code com.hbm.tileentity.TilePort.PortDef}: the shape of one machine port group - the
 * cells the port node occupies and the absolute connection points it may link through.
 *
 * <p>{@link #portSlots} is the one addition over the original: the per-cell item slots a hopper
 * (or a conditional-access caller) may use through this cell, mirroring the original
 * {@code getAccessibleSlotsFromSide(x, y, z, side)} answers. It stays {@code null} ("no item
 * access defined on the def") unless a machine sets it through {@link #withSlots(int[])}.
 * {@link #combine} keeps slots only when every merged def carries the same array.</p>
 */
public class PortDef {
    public BlockPos[] portPositions;
    public DirPos[] portConnections;
    /** Per-cell accessible item slots, or {@code null} when the def defines none. */
    public int[] portSlots;

    public PortDef atPos(BlockPos... pos) {
        this.portPositions = pos;
        return this;
    }

    public PortDef withCon(DirPos... pos) {
        this.portConnections = pos;
        return this;
    }

    public PortDef withSlots(int[] slots) {
        this.portSlots = slots;
        return this;
    }

    /** {@code PortDef.make(x, y, z, dirs)}: one cell linking to its neighbours in {@code dirs}. */
    public static PortDef make(int x, int y, int z, Direction... dirs) {
        return make(new BlockPos(x, y, z), dirs);
    }

    /** {@code PortDef.make} with a {@link BlockPos} cell. */
    public static PortDef make(BlockPos pos, Direction... dirs) {
        DirPos[] cons = new DirPos[dirs.length];
        for (int i = 0; i < cons.length; i++) {
            cons[i] = new DirPos(pos.relative(dirs[i]), dirs[i]);
        }
        return new PortDef().atPos(pos).withCon(cons);
    }

    /** {@code PortDef.combine}: merges positions and connections of every def into one passthrough def. */
    public static PortDef combine(PortDef... defs) {
        PortDef single = new PortDef();
        List<BlockPos> pos = new ArrayList<>();
        List<DirPos> con = new ArrayList<>();
        int[] slots = null;
        boolean slotsConsistent = defs.length > 0;
        for (PortDef def : defs) {
            for (BlockPos p : def.portPositions) pos.add(p);
            for (DirPos c : def.portConnections) con.add(c);
            if (def.portSlots == null) {
                slotsConsistent = false;
            } else if (slots == null) {
                slots = def.portSlots;
            } else if (!Arrays.equals(slots, def.portSlots)) {
                slotsConsistent = false;
            }
        }
        single.atPos(pos.toArray(new BlockPos[0])).withCon(con.toArray(new DirPos[0]));
        if (slotsConsistent) single.withSlots(slots);
        return single;
    }
}
