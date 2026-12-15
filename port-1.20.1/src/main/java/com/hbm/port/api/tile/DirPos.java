package com.hbm.port.api.tile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of {@code com.hbm.util.fauxpointtwelve.DirPos}: an absolute target position plus the
 * direction from the owning port cell towards it. {@link #compare(int, int, int)} is the helper
 * the original conditional inventory access used to match an interacting cell against a port.
 */
public record DirPos(BlockPos target, Direction dir) {
    public DirPos {
        target = target.immutable();
    }

    /** {@code DirPos.compare(x, y, z)}: whether the stored position equals the given cell. */
    public boolean compare(int x, int y, int z) {
        return this.target.getX() == x && this.target.getY() == y && this.target.getZ() == z;
    }

    /** {@code DirPos.compare(BlockPos)} convenience form. */
    public boolean compare(BlockPos pos) {
        return this.target.equals(pos);
    }
}
