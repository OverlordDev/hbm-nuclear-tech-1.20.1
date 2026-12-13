package com.hbm.port.machine.utilmachines;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Geometry of the hydraulic fracking tower.
 *
 * <p>{@code MachineFrackingTower.getDimensions()} is the 1 x 1 column {@code {3, 0, 0, 0, 0, 0}}
 * with {@code getOffset() == 0}, so the block the item is used on becomes the core directly. The
 * {@code checkRequirement}/{@code fillSpace} pair adds five more boxes, all of them verbatim from
 * the original:</p>
 *
 * <ul>
 *   <li>{@code {1, 0, 3, 3, 3, 3}} at {@code y + 2}: the 7 x 7 x 2 base slab;</li>
 *   <li>four times {@code {-1, 2, 0, 1, 0, 1}} at {@code (x - 2, y + 2, z - 2)},
 *       {@code (x - 2, y + 2, z + 3)}, {@code (x + 3, y + 2, z - 2)} and
 *       {@code (x + 3, y + 2, z + 3)}, rotated NORTH: the four 2 x 2 x 2 corner feet;</li>
 *   <li>{@code {10, -4, 2, 2, 2, 2}}: the 5 x 5 x 7 lower tower;</li>
 *   <li>{@code {24, -9, 1, 1, 1, 1}}: the 3 x 3 x 16 derrick;</li>
 *   <li>{@code {1, 0, 1, 1, -2, 3}} at {@code y + 15}, rotated WEST: the 3 x 2 x 2 top nozzle that
 *       sticks out of the derrick on the +Z side.</li>
 * </ul>
 *
 * <p>The last box is checked with the placement facing in the original but always filled with WEST,
 * so the check and the fill disagree for every facing except WEST. The port keeps the fill geometry
 * for both, because that is the set the machine actually occupies; the nozzle is part of the tower.
 * The corners and the nozzle boxes together give the 445 cells the port fills and checks.</p>
 *
 * <p>The fluid and power ports are the {@code TilePortShapes.horizontal} entry of the core itself
 * (all four horizontals plus down). The original gives every dummy a
 * {@code TileEntityProxyCombo(false, true, true)}, but only the core carries a {@code TilePort}, so
 * only the core's sides ever connect; the port therefore leaves the 444 shells without a block
 * entity instead of making the whole hull connectable.</p>
 */
public final class FrackingTowerLayout {
    /** {@code MachineFrackingTower.getDimensions()}. */
    public static final int[] DIMENSIONS = {3, 0, 0, 0, 0, 0};
    /** {@code getOffset()}: the clicked block is the core. */
    public static final int OFFSET = 0;
    /** Half-width of the 7 x 7 base slab. */
    public static final int RADIUS = 3;
    /** Lowest cell relative to the core ({@code y - 9}). */
    public static final int BELOW = 9;
    /** Highest cell relative to the core ({@code y + 24}). */
    public static final int ABOVE = 24;
    /** 445 cells, core included. */
    public static final int CELL_COUNT = 445;
    public static final int PART_COUNT = CELL_COUNT - 1;

    public static final UtilMachineShape SHAPE = build();

    private FrackingTowerLayout() { }

    private static UtilMachineShape build() {
        Set<BlockPos> cells = new LinkedHashSet<>();
        UtilMachineShape.add(cells, BlockPos.ZERO, UtilMachineShape.box(3, 0, 0, 0, 0, 0));
        UtilMachineShape.add(cells, new BlockPos(0, 2, 0), UtilMachineShape.box(1, 0, 3, 3, 3, 3));
        UtilMachineShape.add(cells, new BlockPos(-2, 2, -2), UtilMachineShape.rotatedBox(-1, 2, 0, 1, 0, 1, Direction.NORTH));
        UtilMachineShape.add(cells, new BlockPos(-2, 2, 3), UtilMachineShape.rotatedBox(-1, 2, 0, 1, 0, 1, Direction.NORTH));
        UtilMachineShape.add(cells, new BlockPos(3, 2, -2), UtilMachineShape.rotatedBox(-1, 2, 0, 1, 0, 1, Direction.NORTH));
        UtilMachineShape.add(cells, new BlockPos(3, 2, 3), UtilMachineShape.rotatedBox(-1, 2, 0, 1, 0, 1, Direction.NORTH));
        UtilMachineShape.add(cells, BlockPos.ZERO, UtilMachineShape.box(10, -4, 2, 2, 2, 2));
        UtilMachineShape.add(cells, BlockPos.ZERO, UtilMachineShape.box(24, -9, 1, 1, 1, 1));
        UtilMachineShape.add(cells, new BlockPos(0, 15, 0), UtilMachineShape.rotatedBox(1, 0, 1, 1, -2, 3, Direction.WEST));
        Set<BlockPos> ports = new LinkedHashSet<>();
        ports.add(BlockPos.ZERO);
        return new UtilMachineShape(OFFSET, RADIUS, RADIUS, BELOW, ABOVE, cells, ports);
    }

    /** {@code getPorts()}: {@code TilePortShapes.horizontal}, i.e. the core's four sides and down. */
    public static final Direction[] PORT_SIDES = {
            Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH, Direction.DOWN
    };
}
