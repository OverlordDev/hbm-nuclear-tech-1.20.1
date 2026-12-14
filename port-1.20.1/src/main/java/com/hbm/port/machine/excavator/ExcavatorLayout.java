package com.hbm.port.machine.excavator;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineExcavator}, a {@code BlockDummyable}.
 *
 * <p>{@code getDimensions()} is {@code {3, 0, 3, 3, 3, 3}} with {@code getOffset() == 3} and
 * {@code getHeightOffset() == 3}: the clicked cell becomes the bottom front centre of the machine,
 * the core sits three blocks behind it and three blocks above it. The main body is therefore a
 * 7 x 7 x 4 block box centred on the core ({@code y} to {@code y + 3}), exactly the loop bounds of
 * {@code MultiblockHandlerXR.fillSpace}.</p>
 *
 * <p>The original then calls {@code fillSpace} three more times with negative upward bounds, which
 * extends the machine three blocks below the core. Because the bounds are not symmetric, each lower
 * layer is a frame rather than a closed box:</p>
 *
 * <pre>
 * {-1, 3,  3, -2,  3, -2}  x -3..-2, z -3..-2   2 x 2 corner post
 * {-1, 3,  3, -2, -2,  3}  x  2.. 3, z -3..-2   2 x 2 corner post
 * {-1, 3, -2,  3,  3,  3}  x -3.. 3, z  2.. 3   7 x 2 front strip
 * </pre>
 *
 * <p>That is 22 cells per lower layer and 27 open cells around the drill; together with the main
 * body the multiblock is 262 cells (261 shells plus the core). The boxes are rotated by
 * {@code MultiblockHandlerXR.rotate} with the placement facing, so the frame turns with the machine
 * while the cell count stays the same.</p>
 *
 * <p>All four volumes are anchored at the core, including the check: the override of
 * {@code checkRequirement} shifts the coordinates before calling {@code checkSpace}, so the cell
 * excluded from the placement check is the core, not the clicked anchor.</p>
 *
 * <p>Ports are exactly {@code TileEntityMachineExcavator.getPorts()}:
 * {@code dir = facing}, {@code rot = dir.getRotation(UP)} in 1.7.10 terms (1.20
 * {@link Direction#getClockWise()}), then two cells on the front face at {@code y + 1} left and
 * right of centre, one cell on each lateral face at {@code y + 1}. In the original those four cells
 * are {@code makeExtra} proxies with a {@code TileEntityProxyCombo().power().fluid()}.</p>
 */
public final class ExcavatorLayout {
    /** {@code MachineExcavator.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {3, 0, 3, 3, 3, 3};
    /** {@code MachineExcavator.getAllDimensions()}, verbatim. */
    public static final int[][] ALL_DIMENSIONS = {
            {3, 0, 3, 3, 3, 3},
            {-1, 3, 3, -2, 3, -2},
            {-1, 3, 3, -2, -2, 3},
            {-1, 3, -2, 3, 3, 3},
    };
    /** {@code MachineExcavator.getOffset()}: the core is three blocks behind the clicked cell. */
    public static final int OFFSET = 3;
    /** {@code MachineExcavator.getHeightOffset()}: the core is three blocks above the clicked cell. */
    public static final int HEIGHT_OFFSET = 3;
    /** Half-width of the main body and the largest part-state offset. */
    public static final int RADIUS = 3;
    /** Lowest cell relative to the core (the lower frame reaches {@code y - 3}). */
    public static final int BELOW = 3;
    /** Highest cell relative to the core. */
    public static final int ABOVE = 3;
    /** 7 x 7 x 4 main body plus three 22-cell lower layers. */
    public static final int CELL_COUNT = 262;
    public static final int PART_COUNT = CELL_COUNT - 1;

    private ExcavatorLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = click - facing * offset, then + height offset. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET).above(HEIGHT_OFFSET);
    }

    /** Every cell the original {@code fillSpace} writes, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        for (int[] dims : ALL_DIMENSIONS) addDims(result, core, dims, facing);
        return List.copyOf(result);
    }

    /** The four original port cells with the direction pointing away from the machine. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        Direction rot = facing.getClockWise();
        return List.of(
                new Port(core.relative(facing, 3).relative(rot).above(1), facing),
                new Port(core.relative(facing, 3).relative(rot.getOpposite()).above(1), facing),
                new Port(core.relative(rot, 3).above(1), rot),
                new Port(core.relative(rot, -3).above(1), rot.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** Helper for tests and diagnostics: the port cells without their sides. */
    public static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Port port : ports(core, facing)) result.add(port.pos());
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the core must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /**
     * {@code MultiblockHandlerXR.rotate}: the reference frame is "looking north", ordered
     * up, down, north, south, west, east. SOUTH leaves the array unchanged.
     */
    public static int[] rotate(int[] dims, Direction facing) {
        return switch (facing) {
            case SOUTH -> dims.clone();
            case NORTH -> new int[]{dims[0], dims[1], dims[3], dims[2], dims[5], dims[4]};
            case EAST -> new int[]{dims[0], dims[1], dims[5], dims[4], dims[2], dims[3]};
            case WEST -> new int[]{dims[0], dims[1], dims[4], dims[5], dims[3], dims[2]};
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    /** {@code MultiblockHandlerXR.fillSpace} loops, including the negative bounds. */
    private static void addDims(Set<BlockPos> out, BlockPos origin, int[] dims, Direction facing) {
        int[] rot = rotate(dims, facing);
        for (int x = -rot[4]; x <= rot[5]; x++) {
            for (int y = -rot[1]; y <= rot[0]; y++) {
                for (int z = -rot[2]; z <= rot[3]; z++) out.add(origin.offset(x, y, z));
            }
        }
    }

    /** One {@code makeExtra} cell and the side of the machine it sits on. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
