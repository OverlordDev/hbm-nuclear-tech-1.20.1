package com.hbm.port.machine.oreproc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineCrystallizer}.
 *
 * <p>{@code getDimensions()} is {@code {5, 0, 1, 1, 1, 1}} with placement offset 1: the machine is
 * a 3 x 6 x 3 body whose core sits one block behind the clicked anchor, 54 cells in total. The
 * original {@code getAllPorts} marks the four core-level corners as inventory/power/fluid proxies;
 * in the port the core itself carries the networks, so the port cells are plain shell cells.</p>
 */
final class CrystallizerLayout {
    /** {@code MachineCrystallizer.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {5, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    static final int HEIGHT = 5;
    static final int VOLUME = 3 * 6 * 3;

    /** The eight original port entries, in declaration order: x, y, z, side. */
    private static final int[][] PORTS = {
            {1, 0, 1, 5}, {1, 0, 1, 3}, {1, 0, -1, 5}, {1, 0, -1, 2},
            {-1, 0, 1, 4}, {-1, 0, 1, 3}, {-1, 0, -1, 4}, {-1, 0, -1, 2}
    };

    private CrystallizerLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked anchor. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 3 x 6 x 3 volume around the core, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    BlockPos pos = core.offset(x, y, z);
                    if (!pos.equals(core)) result.add(pos);
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code getAllPorts}/ {@code rotatePorts}: the eight entries, rotated with the machine. */
    static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(PORTS.length);
        for (int[] port : PORTS) {
            int[] rotated = rotate(port[0], port[2], facing);
            result.add(new Port(core.offset(rotated[0], port[1], rotated[1]), rotateSide(Direction.from3DDataValue(port[3]), facing)));
        }
        return List.copyOf(result);
    }

    /** The four distinct port cells at core level. */
    static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Port port : ports(core, facing)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor is replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** {@code MultiblockHandlerXR.rotate} applied to a horizontal offset. */
    static int[] rotate(int x, int z, Direction facing) {
        int rightX = -facing.getStepZ();
        int rightZ = facing.getStepX();
        return new int[]{x * rightX + z * facing.getStepX(), x * rightZ + z * facing.getStepZ()};
    }

    private static Direction rotateSide(Direction side, Direction facing) {
        int[] rotated = rotate(side.getStepX(), side.getStepZ(), facing);
        for (Direction candidate : Direction.Plane.HORIZONTAL) {
            if (candidate.getStepX() == rotated[0] && candidate.getStepZ() == rotated[1]) return candidate;
        }
        return facing;
    }

    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
