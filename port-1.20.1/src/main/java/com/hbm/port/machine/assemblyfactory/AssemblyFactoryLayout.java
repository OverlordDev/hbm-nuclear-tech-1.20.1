package com.hbm.port.machine.assemblyfactory;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineAssemblyFactory}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 2, 2, 2, 2}} with placement offset 2: the core sits
 * two blocks behind the clicked anchor and the footprint is a 5 x 3 x 5 volume, 75 cells in total.
 * Every horizontal extent is 2, so {@code MultiblockHandlerXR.rotate} turns the box into the same
 * volume for every facing; only the port directions depend on the facing.</p>
 *
 * <p>The sixteen connections are {@code TilePortShapes.purex}: the whole core-level border of the
 * 5 x 5 footprint. The four coolant cells ({@code getCoolantPort()}) and the twelve fluid cells
 * ({@code getFluidPorts()}) are subsets of that ring, and the four item IO positions
 * ({@code getIOPos()}) sit one block outside it, at {@code +-3} along the facing axis and
 * {@code +-1} perpendicular to it.</p>
 */
final class AssemblyFactoryLayout {
    /** {@code MachineAssemblyFactory.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 2, 2, 2, 2};
    /** {@code getOffset()}. */
    static final int OFFSET = 2;
    static final int RADIUS = 2;
    /** {@code getDimensions()[0]}: two blocks above the core layer. */
    static final int HEIGHT = 2;
    static final int VOLUME = 5 * 3 * 5;
    static final int BORDER_CELLS = 16;

    /**
     * The {@code TilePortShapes.purex} ring in declaration order, as world-space x/z offsets from
     * the core. The original tile calls {@code purex(xCoord, yCoord, zCoord)} without rotation,
     * which is why the box being rotation-invariant makes the ring identical for every facing.
     */
    private static final int[][] BORDER = {
            {2, -1}, {2, 0}, {2, 1}, {2, 2},
            {1, 2}, {0, 2}, {-1, 2}, {-2, 2},
            {-2, 1}, {-2, 0}, {-2, -1}, {-2, -2},
            {-1, -2}, {0, -2}, {1, -2}, {2, -2}
    };

    private AssemblyFactoryLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits {@code getOffset()} blocks behind the clicked block. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 5 x 3 x 5 volume around the core, core first. */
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

    /** {@code TilePortShapes.purex}, in its declaration order. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(BORDER_CELLS);
        for (int[] cell : BORDER) result.add(core.offset(cell[0], 0, cell[1]));
        return List.copyOf(result);
    }

    /** {@code getIOPos()}: the four item-IO positions outside the footprint, one per module. */
    static List<BlockPos> ioPositions(BlockPos core, Direction facing) {
        Direction along = facing;
        Direction side = rotateClockwise(facing);
        return List.of(
                core.offset(along.getStepX() + side.getStepX() * 3, 0, along.getStepZ() + side.getStepZ() * 3),
                core.offset(-along.getStepX() + side.getStepX() * 3, 0, -along.getStepZ() + side.getStepZ() * 3),
                core.offset(along.getStepX() - side.getStepX() * 3, 0, along.getStepZ() - side.getStepZ() * 3),
                core.offset(-along.getStepX() - side.getStepX() * 3, 0, -along.getStepZ() - side.getStepZ() * 3));
    }

    /** {@code getCoolantPort()}: the four ring cells at {@code +-2} along the facing axis. */
    static List<BlockPos> coolantPositions(BlockPos core, Direction facing) {
        Direction along = facing;
        Direction side = rotateClockwise(facing);
        return List.of(
                core.offset(along.getStepX() * 2 + side.getStepX(), 0, along.getStepZ() * 2 + side.getStepZ()),
                core.offset(along.getStepX() * 2 - side.getStepX(), 0, along.getStepZ() * 2 - side.getStepZ()),
                core.offset(-along.getStepX() * 2 + side.getStepX(), 0, -along.getStepZ() * 2 + side.getStepZ()),
                core.offset(-along.getStepX() * 2 - side.getStepX(), 0, -along.getStepZ() * 2 - side.getStepZ()));
    }

    /** Port test on the part-state offsets: the whole core-level border is a port. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        return dy == 0 && (Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Horizontal clockwise rotation, used for the perpendicular axis of the original port math. */
    static Direction rotateClockwise(Direction facing) {
        return switch (facing) {
            case NORTH -> Direction.EAST;
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST -> Direction.NORTH;
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }
}
