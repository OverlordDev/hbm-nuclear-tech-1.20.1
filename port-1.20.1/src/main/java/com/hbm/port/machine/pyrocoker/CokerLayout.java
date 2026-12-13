package com.hbm.port.machine.pyrocoker;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineCoker}.
 *
 * <p>{@code getDimensions()} is {@code {22, 0, 1, 1, 1, 1}} with placement offset 1: the core sits
 * one block behind the clicked anchor and the main shaft is a 3 x 3 column 23 blocks tall (207
 * cells). {@code getAllDimensions()} adds a 5 x 5 bulge from {@code y + 1} to {@code y + 6} (150
 * cells, 54 of them shared with the shaft) and four single corner columns at {@code (±2, y..y+1,
 * ±2)} whose {@code y + 1} cells are already inside the bulge, so the footprint is 307 cells. Every
 * extra box is symmetric about the core, which is why {@code checkRequirement} can pass
 * {@code ForgeDirection.NORTH} unconditionally without changing the result.</p>
 *
 * <p>The eight ports are exactly {@code TilePortShapes.refinery(x, y, z)}: the four base corners,
 * each with two outward sides. That is the same table the block's rotated {@code getAllPorts} fills;
 * the corner set is invariant under the rotation, so the port cells are facing-independent.</p>
 */
final class CokerLayout {
    /** {@code MachineCoker.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {22, 0, 1, 1, 1, 1};
    /** {@code MachineCoker.getAllDimensions()}, verbatim; only the first six values are boxes. */
    static final int[][] ALL_DIMENSIONS = {
            {22, 0, 1, 1, 1, 1},
            {5, 0, 2, 2, 2, 2, 0, 1, 0},
            {0, 1, 0, 0, 0, 0, 2, 1, 2},
            {0, 1, 0, 0, 0, 0, 2, 1, -2},
            {0, 1, 0, 0, 0, 0, -2, 1, 2},
            {0, 1, 0, 0, 0, 0, -2, 1, -2}
    };
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    /** Half-width of the part-state offset encoding on X and Z. */
    static final int RADIUS = 2;
    /** Highest cell above the core, from {@code {22, 0, ...}}. */
    static final int HEIGHT = 22;
    /** {@code occupiedPositions} size: 207 shaft + 96 bulge + 4 corner cells. */
    static final int VOLUME = 307;

    private CokerLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked cell. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the six original boxes around the core, core first, duplicates removed. */
    static List<BlockPos> occupiedPositions(BlockPos core) {
        Set<BlockPos> result = new LinkedHashSet<>();
        result.add(core);
        addBox(result, core, 0, 0, 0, 1, 1, 22, 0);
        addBox(result, core, 0, 1, 0, 2, 2, 5, 0);
        for (int[] corner : new int[][]{{2, 2}, {2, -2}, {-2, 2}, {-2, -2}}) {
            addBox(result, core, corner[0], 1, corner[1], 0, 0, 0, 1);
        }
        return List.copyOf(result);
    }

    /** One {@code MultiblockHandlerXR} box: radius on X/Z, height above and below the origin. */
    private static void addBox(Set<BlockPos> out, BlockPos core, int ox, int oy, int oz,
            int radiusX, int radiusZ, int up, int down) {
        for (int x = -radiusX; x <= radiusX; x++) {
            for (int y = -down; y <= up; y++) {
                for (int z = -radiusZ; z <= radiusZ; z++) out.add(core.offset(ox + x, oy + y, oz + z));
            }
        }
    }

    /** {@code TilePortShapes.refinery}, in its declaration order. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(-1, 0, -1), Direction.WEST),
                new Port(core.offset(-1, 0, -1), Direction.NORTH),
                new Port(core.offset(1, 0, -1), Direction.EAST),
                new Port(core.offset(1, 0, -1), Direction.NORTH),
                new Port(core.offset(1, 0, 1), Direction.EAST),
                new Port(core.offset(1, 0, 1), Direction.SOUTH),
                new Port(core.offset(-1, 0, 1), Direction.WEST),
                new Port(core.offset(-1, 0, 1), Direction.SOUTH));
    }

    /** The four distinct port cells, in port order. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Port port : ports(core)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** Port test on the part-state offsets, without allocating the position list. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        int x = dx - RADIUS;
        int z = dz - RADIUS;
        return dy == 0 && Math.abs(x) == 1 && Math.abs(z) == 1;
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace} for the full six-box shape: every cell except
     * the clicked anchor must be replaceable.
     */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Port position plus the direction pointing away from the machine. */
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
