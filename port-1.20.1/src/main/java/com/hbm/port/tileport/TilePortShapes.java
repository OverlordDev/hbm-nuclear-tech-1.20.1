package com.hbm.port.tileport;

import com.hbm.port.api.tile.PortDef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of {@code com.hbm.tileentity.TilePortShapes}: the standard port layouts, cell for cell and
 * direction for direction. The metadata-based shapes take the block's facing {@link Direction}
 * instead of the 1.7.10 metadata ordinal: the original {@code ForgeDirection.getOrientation(meta - 10)}
 * maps the same six ordinals the 1.20 {@code Direction} enum uses, and
 * {@code getRotation(UP)} is {@link Direction#getCounterClockWise(Direction.Axis)} around Y
 * (north -&gt; west -&gt; south -&gt; east), as in the already-ported layout tables.
 */
public final class TilePortShapes {

    private TilePortShapes() { }

    /** Port of the legacy "all around" system, single block port with connections in all directions. */
    public static PortDef[] around(BlockPos pos) {
        return new PortDef[] {
                PortDef.make(pos, Direction.values())
        };
    }

    /** Like around, but the topmost port is shifted up by two blocks. */
    public static PortDef[] mixer(BlockPos pos) {
        return new PortDef[] {
                PortDef.make(pos, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH, Direction.DOWN),
                PortDef.make(pos.above(2), Direction.UP),
        };
    }

    /** Like around, but only the horizontal compass directions (and down). */
    public static PortDef[] horizontal(BlockPos pos) {
        return new PortDef[] {
                PortDef.make(pos, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH, Direction.DOWN),
        };
    }

    /** Assembler-like 8 port with 12 connections. */
    public static PortDef[] assembler(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x - 1, y, z - 1, Direction.WEST, Direction.NORTH),
                PortDef.make(x + 0, y, z - 1, Direction.NORTH),
                PortDef.make(x + 1, y, z - 1, Direction.EAST, Direction.NORTH),
                PortDef.make(x + 1, y, z + 0, Direction.EAST),
                PortDef.make(x + 1, y, z + 1, Direction.EAST, Direction.SOUTH),
                PortDef.make(x + 0, y, z + 1, Direction.SOUTH),
                PortDef.make(x - 1, y, z + 1, Direction.WEST, Direction.SOUTH),
                PortDef.make(x - 1, y, z + 0, Direction.WEST),
        };
    }

    /** PUREX-like 16 port with 20 connections. */
    public static PortDef[] purex(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x + 2, y, z - 1, Direction.EAST),
                PortDef.make(x + 2, y, z + 0, Direction.EAST),
                PortDef.make(x + 2, y, z + 1, Direction.EAST),
                PortDef.make(x + 2, y, z + 2, Direction.EAST, Direction.SOUTH),
                PortDef.make(x + 1, y, z + 2, Direction.SOUTH),
                PortDef.make(x + 0, y, z + 2, Direction.SOUTH),
                PortDef.make(x - 1, y, z + 2, Direction.SOUTH),
                PortDef.make(x - 2, y, z + 2, Direction.WEST, Direction.SOUTH),
                PortDef.make(x - 2, y, z + 1, Direction.WEST),
                PortDef.make(x - 2, y, z + 0, Direction.WEST),
                PortDef.make(x - 2, y, z - 1, Direction.WEST),
                PortDef.make(x - 2, y, z - 2, Direction.WEST, Direction.NORTH),
                PortDef.make(x - 1, y, z - 2, Direction.NORTH),
                PortDef.make(x + 0, y, z - 2, Direction.NORTH),
                PortDef.make(x + 1, y, z - 2, Direction.NORTH),
                PortDef.make(x + 2, y, z - 2, Direction.EAST, Direction.NORTH),
        };
    }

    /** Combination oven-like 16 port with 24 connections. */
    public static PortDef[] comboven(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        PortDef[] ports = new PortDef[16];
        PortDef[] ring = assembler(pos);
        System.arraycopy(ring, 0, ports, 0, 8);
        for (int i = 0; i < 8; i++) {
            BlockPos cell = ring[i].portPositions[0];
            Direction[] dirs = new Direction[ring[i].portConnections.length];
            for (int j = 0; j < dirs.length; j++) dirs[j] = ring[i].portConnections[j].dir();
            ports[8 + i] = PortDef.make(cell.above(1), dirs);
        }
        return ports;
    }

    /** Refinery-like 4 port with 8 connections. */
    public static PortDef[] refinery(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x - 1, y, z - 1, Direction.WEST, Direction.NORTH),
                PortDef.make(x + 1, y, z - 1, Direction.EAST, Direction.NORTH),
                PortDef.make(x + 1, y, z + 1, Direction.EAST, Direction.SOUTH),
                PortDef.make(x - 1, y, z + 1, Direction.WEST, Direction.SOUTH),
        };
    }

    /** Flare stack-like 4 port with 4 connections. */
    public static PortDef[] flare(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x + 0, y, z - 1, Direction.NORTH),
                PortDef.make(x + 1, y, z + 0, Direction.EAST),
                PortDef.make(x + 0, y, z + 1, Direction.SOUTH),
                PortDef.make(x - 1, y, z + 0, Direction.WEST),
        };
    }

    /** Solderer-like 4 port with 8 connections, the battery layout. */
    public static PortDef[] solderer(BlockPos pos, Direction dir) {
        Direction rot = rotation(dir);
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x, y, z, dir, rot.getOpposite()),
                PortDef.make(x + rot.getStepX(), y, z + rot.getStepZ(), dir, rot),
                PortDef.make(x - dir.getStepX(), y, z - dir.getStepZ(), dir.getOpposite(), rot.getOpposite()),
                PortDef.make(x - dir.getStepX() + rot.getStepX(), y, z - dir.getStepZ() + rot.getStepZ(), dir.getOpposite(), rot),
        };
    }

    /** Condenser-like 6 port with 6 connections. */
    public static PortDef[] condenser(BlockPos pos, Direction dir) {
        Direction rot = rotation(dir);
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x + rot.getStepX() * 3, y + 1, z + rot.getStepZ() * 3, rot),
                PortDef.make(x - rot.getStepX() * 3, y + 1, z - rot.getStepZ() * 3, rot.getOpposite()),
                PortDef.make(x + dir.getStepX() - rot.getStepX(), y + 1, z + dir.getStepZ() - rot.getStepZ(), dir),
                PortDef.make(x + dir.getStepX() + rot.getStepX(), y + 1, z + dir.getStepZ() + rot.getStepZ(), dir),
                PortDef.make(x - dir.getStepX() - rot.getStepX(), y + 1, z - dir.getStepZ() - rot.getStepZ(), dir.getOpposite()),
                PortDef.make(x - dir.getStepX() + rot.getStepX(), y + 1, z - dir.getStepZ() + rot.getStepZ(), dir.getOpposite()),
        };
    }

    /** Auxiliary tower-like 4 port with 4 connections. */
    public static PortDef[] auxTower(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x + 0, y, z - 2, Direction.NORTH),
                PortDef.make(x + 2, y, z + 0, Direction.EAST),
                PortDef.make(x + 0, y, z + 2, Direction.SOUTH),
                PortDef.make(x - 2, y, z + 0, Direction.WEST),
        };
    }

    /** Big tower-like 12 port with 12 connections. */
    public static PortDef[] bigTower(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x - 3, y, z - 4, Direction.NORTH),
                PortDef.make(x + 0, y, z - 4, Direction.NORTH),
                PortDef.make(x + 3, y, z - 4, Direction.NORTH),
                PortDef.make(x + 4, y, z - 3, Direction.EAST),
                PortDef.make(x + 4, y, z + 0, Direction.EAST),
                PortDef.make(x + 4, y, z + 3, Direction.EAST),
                PortDef.make(x - 3, y, z + 4, Direction.SOUTH),
                PortDef.make(x + 0, y, z + 4, Direction.SOUTH),
                PortDef.make(x + 3, y, z + 4, Direction.SOUTH),
                PortDef.make(x - 4, y, z - 3, Direction.WEST),
                PortDef.make(x - 4, y, z + 0, Direction.WEST),
                PortDef.make(x - 4, y, z + 3, Direction.WEST),
        };
    }

    /** Six ports, each centered on the face of a 3x3 cube (liquefactor / solidifier). */
    public static PortDef[] liquefactor(BlockPos pos) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        return new PortDef[] {
                PortDef.make(x, y + 3, z, Direction.UP),
                PortDef.make(x, y, z, Direction.DOWN),
                PortDef.make(x + 1, y + 1, z, Direction.EAST),
                PortDef.make(x - 1, y + 1, z, Direction.WEST),
                PortDef.make(x, y + 1, z + 1, Direction.SOUTH),
                PortDef.make(x, y + 1, z - 1, Direction.NORTH)
        };
    }

    /** {@code ForgeDirection.getRotation(UP)}: north -&gt; west -&gt; south -&gt; east -&gt; north. */
    public static Direction rotation(Direction dir) {
        if (dir.getAxis() == Direction.Axis.Y) return Direction.EAST;
        return dir.getCounterClockWise(Direction.Axis.Y);
    }
}
