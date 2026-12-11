package com.hbm.port.machine.oil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachinePumpjack}.
 *
 * <p>{@code getDimensions()} is {@code {3, 0, 0, 0, 0, 6}} with placement offset 0: the clicked
 * block is the core, the tower rises three blocks above it and the walking beam extends six blocks
 * along {@code facing.getRotation(DOWN)} (in 1.20 terms {@link Direction#getCounterClockWise()}).
 * {@code getAllDimensions()} adds two 9-element entries whose last three integers are the
 * {@code (backward, up, left)} offset used by {@code BlockDummyable}:</p>
 *
 * <pre>
 * {3, 0, 0, 0, 0, 6}
 * {0, 0, -1, 1, -2, 4}
 * {0, 0, 1, -1, -1, 5}
 * {0, 0, -1, 1, 1, 1, 0, 0, -3}
 * {0, 0, 1, -1, 2, 2, 0, 0, -3}
 * </pre>
 *
 * <p>The first three entries are the space checks; the last two are the two extra
 * {@code MultiblockHandlerXR.fillSpace} groups at the core shifted three blocks sideways. The
 * original checks a slightly larger union than it fills, so {@link #canPlace} uses the same union
 * and {@link #occupiedPositions} uses the filled set.</p>
 *
 * <p>Ports are exactly {@code TileEntityMachinePumpjack.getPorts()}: two cells on each side of the
 * beam at two and four blocks from the core, with the outward direction of that side. In the
 * original those four cells are {@code makeExtra} proxies; they are the only parts that carry a
 * {@code PumpjackPartEntity}.</p>
 */
public final class PumpjackLayout {
    /** {@code MachinePumpjack.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {3, 0, 0, 0, 0, 6};
    /** {@code MachinePumpjack.getAllDimensions()}, verbatim. */
    public static final int[][] ALL_DIMENSIONS = {
            {3, 0, 0, 0, 0, 6},
            {0, 0, -1, 1, -2, 4},
            {0, 0, 1, -1, -1, 5},
            {0, 0, -1, 1, 1, 1, 0, 0, -3},
            {0, 0, 1, -1, 2, 2, 0, 0, -3},
    };
    /** The two extra fill groups are shifted three blocks along the lateral axis. */
    public static final int LATERAL_SHIFT = 3;

    private PumpjackLayout() { }

    /** {@code ForgeDirection.getRotation(DOWN)}; NORTH becomes WEST in 1.7.10. */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getCounterClockWise();
    }

    /** Filled cells: the main beam plus the two extra groups, duplicates removed. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        addDims(result, core, DIMENSIONS, facing);
        BlockPos shifted = core.relative(lateral(facing), LATERAL_SHIFT);
        addDims(result, shifted, ALL_DIMENSIONS[3], facing);
        addDims(result, shifted, ALL_DIMENSIONS[4], facing);
        return List.copyOf(result);
    }

    /**
     * The union the original {@code checkRequirement} tests: the standard box plus the two
     * irregular {@code MultiblockHandlerXR.checkSpace} shapes, all anchored at the core.
     */
    public static List<BlockPos> placementCheckPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        addDims(result, core, DIMENSIONS, facing);
        addDims(result, core, ALL_DIMENSIONS[1], facing);
        addDims(result, core, ALL_DIMENSIONS[2], facing);
        return List.copyOf(result);
    }

    /**
     * The four original ports. {@code TileEntityMachinePumpjack.getPorts()} walks
     * {@code rot = dir.getRotation(DOWN)} at two and four blocks, one block to each side of the
     * beam, and points the port away from the machine on that side.
     */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(lateral, 2).relative(facing), facing),
                new Port(core.relative(lateral, 2).relative(facing.getOpposite()), facing.getOpposite()),
                new Port(core.relative(lateral, 4).relative(facing), facing),
                new Port(core.relative(lateral, 4).relative(facing.getOpposite()), facing.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every checked cell except the anchor is replaceable. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : placementCheckPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /**
     * {@code MultiblockHandlerXR.rotate}: the reference frame is "looking north" with the six
     * values ordered up, down, north, south, west, east. SOUTH leaves the array unchanged.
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

    /** {@code MultiblockHandlerXR.fillSpace} loops, including negative bounds. */
    private static void addDims(Set<BlockPos> out, BlockPos origin, int[] dims, Direction facing) {
        int[] rot = rotate(dims, facing);
        for (int x = -rot[4]; x <= rot[5]; x++) {
            for (int y = -rot[1]; y <= rot[0]; y++) {
                for (int z = -rot[2]; z <= rot[3]; z++) out.add(origin.offset(x, y, z));
            }
        }
    }

    /** Port position plus the direction pointing away from the machine. */
    public record Port(BlockPos pos, Direction side) { }

    /** Helper for tests and diagnostics: the four port cells as a plain list. */
    public static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Port port : ports(core, facing)) result.add(port.pos());
        return List.copyOf(result);
    }
}
