package com.hbm.port.machine.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of {@code MachineFusionTorus.layout} and the parts of the dummyable geometry that the
 * torus needs.
 *
 * <p>The original stores three 15 x 15 layers and mirrors them vertically: layer index
 * {@code iy} of the five-block-tall shell maps to layout layer {@code iy > 2 ? 4 - iy : iy}.
 * Values are the {@code fusion_component} metadata: 0 air, 1 BSCCO coils (metadata 1,
 * torch-welded), 2 blanket (metadata 2) and 3 piping (metadata 3). The cell at
 * {@code (7, 0, 7)} holds the controller instead of a component, exactly like
 * {@code TileEntityFusionTorusStruct} skips it.</p>
 *
 * <p>The shell is a 15 x 15 footprint centred on the controller with the controller on the
 * bottom layer; the original {@code getDimensions()} is {@code {4, 0, 7, 7, 7, 7}} (four
 * blocks up, seven in every horizontal direction). The layout is symmetric under 90 degree
 * rotations, so the port does not need the original facing metadata.</p>
 */
public final class FusionLayout {
    public static final int SIZE = 15;
    public static final int RADIUS = 7;
    public static final int HEIGHT = 5;
    public static final int CORE_X = 7;
    public static final int CORE_Y = 0;
    public static final int CORE_Z = 7;

    /** Original {@code MachineFusionTorus.layout}, copied verbatim. */
    public static final int[][][] LAYOUT = {
        {
            {0,0,0,0,3,3,3,3,3,3,3,0,0,0,0},
            {0,0,0,3,1,1,1,1,1,1,1,3,0,0,0},
            {0,0,3,1,1,1,1,1,1,1,1,1,3,0,0},
            {0,3,1,1,1,1,1,1,1,1,1,1,1,3,0},
            {3,1,1,1,1,3,3,3,3,3,1,1,1,1,3},
            {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
            {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
            {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
            {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
            {3,1,1,1,3,3,3,3,3,3,3,1,1,1,3},
            {3,1,1,1,1,3,3,3,3,3,1,1,1,1,3},
            {0,3,1,1,1,1,1,1,1,1,1,1,1,3,0},
            {0,0,3,1,1,1,1,1,1,1,1,1,3,0,0},
            {0,0,0,3,1,1,1,1,1,1,1,3,0,0,0},
            {0,0,0,0,3,3,3,3,3,3,3,0,0,0,0},
        },
        {
            {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
            {0,0,0,1,1,1,1,1,1,1,1,1,0,0,0},
            {0,0,1,1,2,2,2,2,2,2,2,1,1,0,0},
            {0,1,1,2,1,1,1,1,1,1,1,2,1,1,0},
            {1,1,2,1,1,1,1,1,1,1,1,1,2,1,1},
            {1,1,2,1,1,3,3,3,3,3,1,1,2,1,1},
            {3,1,2,1,1,3,3,3,3,3,1,1,2,1,3},
            {3,1,2,1,1,3,3,3,3,3,1,1,2,1,3},
            {3,1,2,1,1,3,3,3,3,3,1,1,2,1,3},
            {1,1,2,1,1,3,3,3,3,3,1,1,2,1,1},
            {1,1,2,1,1,1,1,1,1,1,1,1,2,1,1},
            {0,1,1,2,1,1,1,1,1,1,1,2,1,1,0},
            {0,0,1,1,2,2,2,2,2,2,2,1,1,0,0},
            {0,0,0,1,1,1,1,1,1,1,1,1,0,0,0},
            {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
        },
        {
            {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
            {0,0,0,1,2,2,2,2,2,2,2,1,0,0,0},
            {0,0,1,2,2,2,2,2,2,2,2,2,1,0,0},
            {0,1,2,2,2,2,2,2,2,2,2,2,2,1,0},
            {1,2,2,2,1,1,1,1,1,1,1,2,2,2,1},
            {1,2,2,2,1,3,3,3,3,3,1,2,2,2,1},
            {3,2,2,2,1,3,3,3,3,3,1,2,2,2,3},
            {3,2,2,2,1,3,3,3,3,3,1,2,2,2,3},
            {3,2,2,2,1,3,3,3,3,3,1,2,2,2,3},
            {1,2,2,2,1,3,3,3,3,3,1,2,2,2,1},
            {1,2,2,2,1,1,1,1,1,1,1,2,2,2,1},
            {0,1,2,2,2,2,2,2,2,2,2,2,2,1,0},
            {0,0,1,2,2,2,2,2,2,2,2,2,1,0,0},
            {0,0,0,1,2,2,2,2,2,2,2,1,0,0,0},
            {0,0,0,0,1,1,3,3,3,1,1,0,0,0,0},
        },
    };

    /** {@code MachineFusionTorus.getAllPorts}: the 26 port cells, relative to the core. */
    public static final int[][] PORTS = {
        {0, 4, 0}, {0, 0, 0},
        {2, 0, 6}, {2, 4, 6}, {2, 0, -6}, {2, 4, -6},
        {-2, 0, 6}, {-2, 4, 6}, {-2, 0, -6}, {-2, 4, -6},
        {6, 0, 0}, {6, 4, 0}, {6, 0, 2}, {6, 4, 2}, {6, 0, -2}, {6, 4, -2},
        {-6, 0, 0}, {-6, 4, 0}, {-6, 0, 2}, {-6, 4, 2}, {-6, 0, -2}, {-6, 4, -2},
        {0, 0, 6}, {0, 4, 6}, {0, 0, -6}, {0, 4, -6},
    };

    /** The four network nodes: {@code core + dir * 7} at {@code y + 2}. */
    public static final Direction[] NODE_SIDES = {
        Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private FusionLayout() { }

    /** {@code iy > 2 ? 4 - iy : iy}. */
    public static int layer(int y) {
        return y > 2 ? 4 - y : y;
    }

    /** Layout value at a relative offset, or 0 outside the footprint. */
    public static int at(int dx, int dy, int dz) {
        if (dx < -RADIUS || dx > RADIUS || dy < 0 || dy > 4 || dz < -RADIUS || dz > RADIUS) return 0;
        return LAYOUT[layer(dy)][dx + RADIUS][dz + RADIUS];
    }

    /** True for the controller cell itself (layout 3, but replaced by the core block). */
    public static boolean isCoreCell(int dx, int dy, int dz) {
        return dx == 0 && dy == CORE_Y && dz == 0;
    }

    public static boolean isPort(int dx, int dy, int dz) {
        for (int[] port : PORTS) if (port[0] == dx && port[1] == dy && port[2] == dz) return true;
        return false;
    }

    public static BlockPos nodePos(BlockPos core, Direction side) {
        return core.offset(side.getStepX() * RADIUS, 2, side.getStepZ() * RADIUS);
    }

    /** Number of component cells per variant (index 0 = variant 1 .. 3) including the core. */
    public static int[] variantCounts() {
        int[] counts = new int[3];
        for (int dy = 0; dy < HEIGHT; dy++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    int value = at(dx, dy, dz);
                    if (value > 0) counts[value - 1]++;
                }
            }
        }
        return counts;
    }
}
