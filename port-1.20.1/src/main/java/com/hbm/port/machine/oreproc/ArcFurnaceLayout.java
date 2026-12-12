package com.hbm.port.machine.oreproc;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineArcFurnaceLarge}.
 *
 * <p>{@code getDimensions()} is {@code {4, 0, 2, 2, 2, 2}} with placement offset 2, i.e. a 5 x 5 x 5
 * body centred on the core. On top of that the original {@code fillSpace} calls
 * {@code MultiblockHandlerXR.fillSpace} with {@code {4, 0, 3, -2, 1, 1}}, a 3 x 5 rear annex that
 * overlaps the body's back layer and adds one more layer behind it. 125 + 15 = 140 cells.</p>
 *
 * <p>The six original port entries are the core-level perimeter cells facing the machine's front
 * and sides; in the port the core carries the energy network, so they stay plain shell cells.</p>
 */
final class ArcFurnaceLayout {
    /** {@code MachineArcFurnaceLarge.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {4, 0, 2, 2, 2, 2};
    /** {@code MultiblockHandlerXR.fillSpace} extra dimensions. */
    static final int[] EXTRA_DIMENSIONS = {4, 0, 3, -2, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 2;
    static final int RADIUS = 2;
    static final int HEIGHT = 4;
    static final int VOLUME = 5 * 5 * 5 + 3 * 5;

    /** The six original port entries, in declaration order: x, y, z, side. */
    private static final int[][] PORTS = {
            {1, 0, 2, 3}, {-1, 0, 2, 3}, {2, 0, 1, 5}, {2, 0, -1, 5}, {-2, 0, 1, 4}, {-2, 0, -1, 4}
    };

    private ArcFurnaceLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits two blocks behind the clicked anchor. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** The 5 x 5 x 5 body plus the one rear-annex layer that is not already inside it. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>(VOLUME);
        result.add(core);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    result.add(core.offset(x, y, z));
                }
            }
        }
        Direction behind = facing.getOpposite();
        for (int y = 0; y <= HEIGHT; y++) {
            for (int side = -1; side <= 1; side++) {
                result.add(core.offset(behind.getStepX() * 3 + perpendicularX(facing, side), y,
                        behind.getStepZ() * 3 + perpendicularZ(facing, side)));
            }
        }
        return List.copyOf(result);
    }

    /** {@code getAllPorts}: the six cells, rotated with the machine. */
    static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(PORTS.length);
        for (int[] port : PORTS) {
            int[] rotated = rotate(port[0], port[2], facing);
            Direction side = rotateSide(Direction.from3DDataValue(port[3]), facing);
            result.add(new Port(core.offset(rotated[0], port[1], rotated[1]), side));
        }
        return List.copyOf(result);
    }

    /** The six distinct port cells. */
    static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(6);
        for (Port port : ports(core, facing)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor is replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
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

    private static int perpendicularX(Direction facing, int side) {
        return -facing.getStepZ() * side;
    }

    private static int perpendicularZ(Direction facing, int side) {
        return facing.getStepX() * side;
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
