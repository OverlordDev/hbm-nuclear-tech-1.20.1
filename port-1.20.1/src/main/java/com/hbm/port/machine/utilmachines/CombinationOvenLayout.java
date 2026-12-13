package com.hbm.port.machine.utilmachines;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;

/**
 * Geometry of the combination oven: {@code FurnaceCombination.getDimensions()} is
 * {@code {1, 0, 1, 1, 1, 1}} with {@code getOffset() == 1}, i.e. a 3 x 2 x 3 brick cube whose core is
 * the bottom centre cell.
 *
 * <p>The sixteen port cells are the complete {@code TilePortShapes.comboven} table: the eight rim
 * cells of the bottom layer and the eight rim cells of the top layer, each with its outward and its
 * two diagonal connections. Only the top centre cell is not a port. The block calls
 * {@code makeExtra} on those sixteen cells, so every one of them becomes a
 * {@code TileEntityProxyCombo().inventory().fluid()}; the port part entity forwards both the item
 * handler and the fluid node to the core.</p>
 */
public final class CombinationOvenLayout {
    /** {@code FurnaceCombination.getDimensions()}. */
    public static final int[] DIMENSIONS = {1, 0, 1, 1, 1, 1};
    /** {@code FurnaceCombination.getOffset()}. */
    public static final int OFFSET = 1;
    /** Horizontal radius of the 3 x 3 footprint. */
    public static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: one block above the core. */
    public static final int HEIGHT = 1;
    /** 3 x 2 x 3 cells, core included. */
    public static final int VOLUME = 18;
    /** The seventeen invisible shells of the cube. */
    public static final int PART_COUNT = VOLUME - 1;
    /** The sixteen {@code comboven} port cells. */
    public static final int PORT_COUNT = 16;

    public static final UtilMachineShape SHAPE = build();

    private CombinationOvenLayout() { }

    private static UtilMachineShape build() {
        List<BlockPos> cells = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) cells.add(new BlockPos(x, y, z));
            }
        }
        Set<BlockPos> ports = new LinkedHashSet<>();
        for (int y = 0; y <= HEIGHT; y++) {
            ports.add(new BlockPos(-1, y, -1));
            ports.add(new BlockPos(0, y, -1));
            ports.add(new BlockPos(1, y, -1));
            ports.add(new BlockPos(1, y, 0));
            ports.add(new BlockPos(1, y, 1));
            ports.add(new BlockPos(0, y, 1));
            ports.add(new BlockPos(-1, y, 1));
            ports.add(new BlockPos(-1, y, 0));
        }
        return new UtilMachineShape(OFFSET, RADIUS, RADIUS, 0, HEIGHT, cells, ports);
    }
}
