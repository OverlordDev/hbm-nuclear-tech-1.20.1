package com.hbm.port.machine.deuterium;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineBigAssTank}.
 *
 * <p>{@code getDimensions()} is {@code {5, 0, 4, 4, 4, 4}} with placement offset 6; the main body
 * is 11 x 6 x 13. The original {@code getAllDimensions()} adds six side wings/end caps, which are
 * merged here into one 594-cell footprint. The two ports are {@code core +/-
 * facing * 6}, exactly like {@code TileEntityMachineBigAssTank.getPorts()}.</p>
 */
public final class BigAssTankLayout {
    /** {@code MachineBigAssTank.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {5, 0, 4, 4, 4, 4};
    /** {@code MachineBigAssTank.getOffset()}. */
    public static final int OFFSET = 6;
    /** {@code getAllDimensions()}: the six additional boxes of the cross-shaped body. */
    public static final int[][] EXTRA_DIMENSIONS = {
            {4, 0, 5, -4, 2, 2},
            {4, 0, -4, 5, 2, 2},
            {4, 0, 2, 2, 5, -4},
            {4, 0, 2, 2, -4, 5},
            {3, 0, 6, -5, 0, 0},
            {3, 0, -5, 6, 0, 0}
    };
    /** Union of the main body and the six extra boxes. */
    public static final int VOLUME = 594;
    public static final int PORT_COUNT = 2;
    /** Largest horizontal offset of any cell from the core, used to bias the part state. */
    public static final int BIAS = 6;

    private BigAssTankLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits six blocks behind the click. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the original seven-box footprint, core first. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        result.add(core);
        addBox(result, core, DIMENSIONS, facing);
        for (int[] extra : EXTRA_DIMENSIONS) addBox(result, core, extra, facing);
        return List.copyOf(result);
    }

    private static void addBox(Set<BlockPos> result, BlockPos core, int[] dim, Direction facing) {
        int[] rotated = rotate(dim, facing);
        for (int y = -rotated[1]; y <= rotated[0]; y++) {
            for (int x = -rotated[4]; x <= rotated[5]; x++) {
                for (int z = -rotated[2]; z <= rotated[3]; z++) {
                    result.add(core.offset(x, y, z));
                }
            }
        }
    }

    /** The two port cells of {@code TileEntityMachineBigAssTank.getPorts}. */
    public static List<BlockPos> portCells(BlockPos core, Direction facing) {
        return List.of(core.relative(facing, 6), core.relative(facing, -6));
    }

    /** The two outward port connections, in the original declaration order. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        return List.of(
                new Port(core.relative(facing, 6), facing),
                new Port(core.relative(facing, -6), facing.getOpposite()));
    }

    /** {@code MultiblockHandlerXR.checkSpace} for all seven boxes. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (int[] dim : allDimensions()) {
            int[] rotated = rotate(dim, facing);
            for (int y = -rotated[1]; y <= rotated[0]; y++) {
                for (int x = -rotated[4]; x <= rotated[5]; x++) {
                    for (int z = -rotated[2]; z <= rotated[3]; z++) {
                        BlockPos pos = core.offset(x, y, z);
                        if (pos.equals(anchor)) continue;
                        if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
                        if (!level.getBlockState(pos).canBeReplaced()) return false;
                    }
                }
            }
        }
        return true;
    }

    public static List<int[]> allDimensions() {
        List<int[]> result = new ArrayList<>(1 + EXTRA_DIMENSIONS.length);
        result.add(DIMENSIONS);
        for (int[] extra : EXTRA_DIMENSIONS) result.add(extra);
        return result;
    }

    /** Facing of an already placed core; north when it is missing. */
    public static Direction facingOf(Level level, BlockPos core) {
        if (level == null) return Direction.NORTH;
        var state = level.getBlockState(core);
        return state.hasProperty(BigAssTankBlock.FACING) ? state.getValue(BigAssTankBlock.FACING) : Direction.NORTH;
    }

    /** {@code MultiblockHandlerXR.rotate}. */
    public static int[] rotate(int[] dim, Direction facing) {
        return switch (facing) {
            case SOUTH -> dim;
            case NORTH -> new int[]{dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
            case EAST -> new int[]{dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
            case WEST -> new int[]{dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    /** Port position plus the outward face it connects on. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
