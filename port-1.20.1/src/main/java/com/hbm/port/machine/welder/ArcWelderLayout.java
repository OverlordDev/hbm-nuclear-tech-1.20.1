package com.hbm.port.machine.welder;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineArcWelder}.
 *
 * <p>{@code getDimensions()} is {@code {1, 0, 1, 0, 1, 1}} with placement offset 0: the core is
 * the clicked block and the body is a 3 x 2 x 2 volume of twelve cells. The extents are not
 * symmetric ({@code north = 1, south = 0}), so {@code MultiblockHandlerXR.rotate} really does move
 * the body around the core; the canonical south-facing cells are rotated with the same matrix as
 * the ports.</p>
 *
 * <p>The ten {@code getAllPorts} entries cover the six ground cells, four of them offering two
 * outward directions. The original {@code TileEntityMachineArcWelder.getPorts()} describes the
 * same six cells through six {@code PortDef}s (core, core + rot, core - rot, core - dir,
 * core - dir + rot, core - dir - rot). Every cell in the port table is therefore one of the tile's
 * port cells.</p>
 */
final class ArcWelderLayout {
    /** {@code MachineArcWelder.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {1, 0, 1, 0, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 0;
    static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: one block above the core layer. */
    static final int HEIGHT = 1;
    static final int VOLUME = 3 * 2 * 2;
    static final int PORT_COUNT = 10;
    static final int PORT_CELL_COUNT = 6;

    /** The literal {@code getAllPorts} table in the unrotated (south-facing) frame. */
    private static final int[][] PORT_TABLE = {
            {0, 0, 0, Direction.SOUTH.ordinal()},
            {1, 0, 0, Direction.SOUTH.ordinal()},
            {-1, 0, 0, Direction.SOUTH.ordinal()},
            {1, 0, 0, Direction.EAST.ordinal()},
            {-1, 0, 0, Direction.WEST.ordinal()},
            {0, 0, -1, Direction.NORTH.ordinal()},
            {1, 0, -1, Direction.NORTH.ordinal()},
            {-1, 0, -1, Direction.NORTH.ordinal()},
            {1, 0, -1, Direction.EAST.ordinal()},
            {-1, 0, -1, Direction.WEST.ordinal()},
    };

    /** The unrotated {@code fillSpace} cells: x -1..1, y 0..1, z -1..0, core excluded. */
    private static final List<BlockPos> CANONICAL = buildCanonical();

    private ArcWelderLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: offset 0 puts the core on the clicked block. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor;
    }

    /** Every cell of the rotated 3 x 2 x 2 volume around the core, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (BlockPos local : CANONICAL) result.add(core.offset(rotate(local, facing)));
        return List.copyOf(result);
    }

    /** {@code MachineArcWelder.getAllPorts}, in declaration order, rotated to the facing. */
    static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(PORT_COUNT);
        for (int[] entry : PORT_TABLE) {
            BlockPos pos = core.offset(rotate(new BlockPos(entry[0], entry[1], entry[2]), facing));
            result.add(new Port(pos, rotate(Direction.from3DDataValue(entry[3]), facing)));
        }
        return List.copyOf(result);
    }

    /** The six distinct ground cells that carry a {@code TileEntityProxyCombo} in the original. */
    static List<BlockPos> portCells(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(PORT_CELL_COUNT);
        for (Port port : ports(core, facing)) {
            if (!result.contains(port.pos())) result.add(port.pos());
        }
        return List.copyOf(result);
    }

    /** Port test on the part-state offsets: the whole ground layer is a port. */
    static boolean isPortOffset(int dy) {
        return dy == 0;
    }

    /** {@code MultiblockHandlerXR.rotate}. */
    static int[] rotate(int[] dim, Direction facing) {
        return switch (facing) {
            case SOUTH -> dim;
            case NORTH -> new int[]{dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
            case EAST -> new int[]{dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
            case WEST -> new int[]{dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    /** {@code BlockDummyable.rotatePorts} position rotation for a local offset. */
    static BlockPos rotate(BlockPos local, Direction facing) {
        int x = local.getX();
        int z = local.getZ();
        return switch (facing) {
            case SOUTH -> new BlockPos(x, local.getY(), z);
            case NORTH -> new BlockPos(-x, local.getY(), -z);
            case EAST -> new BlockPos(z, local.getY(), -x);
            case WEST -> new BlockPos(-z, local.getY(), x);
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    /** {@code BlockDummyable.rotatePorts} direction rotation for a local normal. */
    static Direction rotate(Direction dir, Direction facing) {
        if (dir.getAxis().isVertical()) return dir;
        BlockPos rotated = rotate(new BlockPos(dir.getStepX(), 0, dir.getStepZ()), facing);
        return Direction.fromDelta(rotated.getX(), 0, rotated.getZ());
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

    /** Facing of an already placed core; south when it is missing. */
    static Direction facingOf(Level level, BlockPos core) {
        if (level == null) return Direction.SOUTH;
        var state = level.getBlockState(core);
        return state.hasProperty(ArcWelderBlock.FACING) ? state.getValue(ArcWelderBlock.FACING) : Direction.SOUTH;
    }

    private static List<BlockPos> buildCanonical() {
        List<BlockPos> cells = new ArrayList<>(VOLUME - 1);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS - 1; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!pos.equals(BlockPos.ZERO)) cells.add(pos);
                }
            }
        }
        if (cells.size() != VOLUME - 1) throw new IllegalStateException("Arc welder layout has " + (cells.size() + 1) + " cells");
        return List.copyOf(cells);
    }

    /** Port position plus the direction pointing away from the machine. */
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
