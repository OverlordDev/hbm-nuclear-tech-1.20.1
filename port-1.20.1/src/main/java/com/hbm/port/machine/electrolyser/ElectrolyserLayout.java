package com.hbm.port.machine.electrolyser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineElectrolyser}.
 *
 * <p>{@code getDimensions()} is {@code {0, 0, 5, 5, 1, 3}} with placement offset 5, so the core
 * sits five blocks behind the clicked anchor and the body is eleven cells long and five cells
 * wide. {@code getAllDimensions()} adds the narrower upper deck, the five side pillars and the
 * {@code {0, 0, 0, 0, -1, 2}} top pipes which {@code fillSpace} repeats at
 * {@code cx + dir * 4, 2, 0, -2, -4} on {@code y + 3}. The 157 cells are reproduced by the same
 * loops as {@code MultiblockHandlerXR.fillSpace}; note that a negative extent mirrors the loop
 * origin, exactly like the original ({@code down = -1} means {@code y + 1 .. y + up}).</p>
 *
 * <p>The sixteen ports are {@code MachineElectrolyser.getAllPorts}, which is also what
 * {@code TileEntityElectrolyser.getPorts()} derives. The table is authored in the unrotated
 * (south-facing) frame and rotated with the same maths as {@code BlockDummyable.rotatePorts}.
 * Ten of the sixteen cells are on the {@code x = +1}/{-3} columns the original table names while
 * the body occupies {@code x = -1..+3}; the port pass therefore only upgrades the eleven cells
 * that are actually part of the body, exactly like {@code makeExtra} no-ops on air and on the
 * five cells outside the body. The six front/back ports are on the surface; the five east-column
 * cells are interior, which is the original table's own inconsistency and is documented in
 * {@code merge/electrolyser/NOTES.md}.</p>
 */
final class ElectrolyserLayout {
    /** {@code MachineElectrolyser.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {0, 0, 5, 5, 1, 3};
    /** {@code MachineElectrolyser.getOffset()}. */
    static final int OFFSET = 5;
    /** The extra cells of {@code getAllDimensions()} after the main box. */
    static final int[][] EXTRA_DIMENSIONS = {
            {2, -1, 5, 5, 1, 1},
            {3, -3, 5, 5, 0, 0},
            {3, -1, 4, -4, -3, 3},
            {3, -1, 2, -2, -3, 3},
            {3, -1, 0, 0, -3, 3},
            {3, -1, -2, 2, -3, 3},
            {3, -1, -4, 4, -3, 3}
    };
    /** The {@code {0, 0, 0, 0, -1, 2}} top pipe of the last five {@code fillSpace} calls. */
    static final int[] TOP_PIPE = {0, 0, 0, 0, -1, 2};
    /** The five {@code cx + dir * n} centres used for the top pipes, on {@code y + 3}. */
    static final int[] TOP_PIPE_OFFSETS = {4, 2, 0, -2, -4};
    /** Number of cells in the union, core included. */
    static final int VOLUME = 157;
    static final int PORT_COUNT = 16;
    static final int BODY_PORT_COUNT = 11;

    /** The literal {@code getAllPorts} table, in declaration order. */
    private static final int[][] PORT_TABLE = {
            {0, 0, -5, Direction.NORTH.ordinal()},
            {1, 0, -5, Direction.NORTH.ordinal()},
            {-1, 0, -5, Direction.NORTH.ordinal()},
            {0, 0, 5, Direction.SOUTH.ordinal()},
            {1, 0, 5, Direction.SOUTH.ordinal()},
            {-1, 0, 5, Direction.SOUTH.ordinal()},
            {1, 0, -4, Direction.EAST.ordinal()},
            {1, 0, -2, Direction.EAST.ordinal()},
            {1, 0, 0, Direction.EAST.ordinal()},
            {1, 0, 2, Direction.EAST.ordinal()},
            {1, 0, 4, Direction.EAST.ordinal()},
            {-3, 0, -4, Direction.WEST.ordinal()},
            {-3, 0, -2, Direction.WEST.ordinal()},
            {-3, 0, 0, Direction.WEST.ordinal()},
            {-3, 0, 2, Direction.WEST.ordinal()},
            {-3, 0, 4, Direction.WEST.ordinal()}
    };

    private static final Set<BlockPos> CANONICAL = buildCanonical();

    private ElectrolyserLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits five blocks opposite the facing. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** World cells of the structure for a given core and facing, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (BlockPos local : CANONICAL) {
            if (local.equals(BlockPos.ZERO)) continue;
            result.add(core.offset(rotate(local, facing)));
        }
        return List.copyOf(result);
    }

    /** {@code TileEntityElectrolyser.getPorts()}: the sixteen position/direction definitions. */
    static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(PORT_COUNT);
        for (int[] entry : PORT_TABLE) {
            BlockPos pos = core.offset(rotate(new BlockPos(entry[0], entry[1], entry[2]), facing));
            result.add(new Port(pos, rotate(Direction.from3DDataValue(entry[3]), facing)));
        }
        return List.copyOf(result);
    }

    /** Port definitions whose cell is part of the body; only these can carry a proxy. */
    static List<BlockPos> portCells(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(BODY_PORT_COUNT);
        for (Port port : ports(core, facing)) {
            if (!result.contains(port.pos()) && isBodyCell(core, facing, port.pos())) result.add(port.pos());
        }
        return List.copyOf(result);
    }

    private static boolean isBodyCell(BlockPos core, Direction facing, BlockPos pos) {
        return occupiedPositions(core, facing).contains(pos);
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

    /**
     * {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be
     * replaceable. The anchor is skipped because the item is about to replace it.
     */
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
        return state.hasProperty(ElectrolyserBlock.FACING) ? state.getValue(ElectrolyserBlock.FACING) : Direction.SOUTH;
    }

    private static Set<BlockPos> buildCanonical() {
        Set<BlockPos> cells = new HashSet<>(VOLUME * 2);
        addBox(cells, DIMENSIONS, 0, 0, 0);
        for (int[] box : EXTRA_DIMENSIONS) addBox(cells, box, 0, 0, 0);
        for (int offset : TOP_PIPE_OFFSETS) addBox(cells, TOP_PIPE, 0, 3, offset);
        if (cells.size() != VOLUME) throw new IllegalStateException("Electrolyser layout has " + cells.size() + " cells");
        return Set.copyOf(cells);
    }

    /** The exact loop of {@code MultiblockHandlerXR.fillSpace}. */
    private static void addBox(Set<BlockPos> cells, int[] dim, int cx, int cy, int cz) {
        for (int x = cx - dim[4]; x <= cx + dim[5]; x++) {
            for (int y = cy - dim[1]; y <= cy + dim[0]; y++) {
                for (int z = cz - dim[2]; z <= cz + dim[3]; z++) cells.add(new BlockPos(x, y, z));
            }
        }
    }

    /** Port position plus the direction pointing away from the machine. */
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
