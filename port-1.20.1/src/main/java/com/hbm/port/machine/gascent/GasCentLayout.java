package com.hbm.port.machine.gascent;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry and ports of the original {@code MachineGasCent}.
 *
 * <p>{@code getDimensions()} is {@code {3, 0, 0, 0, 0, 0}} with placement offset 0: the clicked
 * block is the core at the bottom and three invisible {@code TileEntityProxyCombo(false, true,
 * true)} parts fill the 1 x 4 x 1 column above it. {@code createNewTileEntity} returns the core for
 * metadata 12..15 and a power+fluid proxy for every metadata 6..11, i.e. all three parts.</p>
 *
 * <p>The core's {@code getPorts()} is {@code TilePortShapes.around(x, y, z)}: one port at the core
 * with all six directions. {@code MachineGasCent.getAllPorts} only lists the four horizontal
 * highlights at relative {@code (0, 0, 0)}; the column's upper cells are ports through their
 * proxies.</p>
 */
public final class GasCentLayout {
    /** {@code getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {3, 0, 0, 0, 0, 0};
    /** {@code getOffset()}. */
    public static final int OFFSET = 0;
    /** {@code dimensions[0]}: the column reaches three blocks above the core. */
    public static final int HEIGHT = 3;
    /** Core plus three parts. */
    public static final int VOLUME = 4;
    /** The four horizontal entries of the original {@code getAllPorts}. */
    public static final Direction[] HIGHLIGHT_PORTS = {
            Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH
    };
    /** {@code TilePortShapes.around}: all six directions at the core. */
    public static final Direction[] PORT_DIRECTIONS = Direction.values();

    private GasCentLayout() { }

    /** {@code getDimensions()}. */
    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    /** {@code getOffset()}. */
    public static int offset() {
        return OFFSET;
    }

    /** Every cell of the column, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) result.add(core.above(y));
        return List.copyOf(result);
    }

    /** {@code TileEntityMachineGasCent.getPorts()}: the core with its six faces. */
    public static List<Port> ports(BlockPos core) {
        List<Port> result = new ArrayList<>(PORT_DIRECTIONS.length);
        for (Direction side : PORT_DIRECTIONS) result.add(new Port(core, side));
        return List.copyOf(result);
    }

    /** {@code BlockDummyable.getAllPorts(dir)}: four horizontal highlight cells at the core. */
    public static List<Port> highlightPorts(BlockPos core) {
        List<Port> result = new ArrayList<>(HIGHLIGHT_PORTS.length);
        for (Direction side : HIGHLIGHT_PORTS) result.add(new Port(core, side));
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: the three cells above the clicked core must be free. */
    public static boolean canPlace(Level level, BlockPos core) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!pos.equals(core) && !level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Port position plus the direction pointing away from the core. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
