package com.hbm.port.machine.oil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineCatalyticCracker}.
 *
 * <p>{@code getDimensions()} is {@code {0, 0, 3, 3, 2, 3}} with placement offset 3: the core sits
 * three blocks behind the clicked anchor, the main slab is one block tall, seven blocks deep and
 * six blocks wide with the core one block off the lateral centre. {@code getAllDimensions()} adds
 * four more rectangular prisms that rise above the slab, the tallest reaching y + 14, so the tower
 * is a 15-block-high irregular structure of 368 cells. All five boxes are rotated by the original
 * {@code MultiblockHandlerXR.rotate}, whose reference frame is facing south.</p>
 *
 * <p>The eight ports are exactly {@code TileEntityMachineCatalyticCracker.getPorts()}: two on the
 * front face, two on the back face and four lateral ones, at three blocks along the facing axis and
 * at two blocks along the rotated axis. {@code MachineCatalyticCracker.getAllPorts} lists the same
 * eight cells after {@code rotatePorts} and {@code makeExtra} turns them into
 * {@code TileEntityProxyCombo(false, false, true)} fluid proxies.</p>
 */
final class CrackerLayout {
    /** {@code MachineCatalyticCracker.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {0, 0, 3, 3, 2, 3};
    /** {@code MachineCatalyticCracker.getAllDimensions()}, verbatim. */
    static final int[][] ALL_DIMENSIONS = {
            {0, 0, 3, 3, 2, 3},
            {8, -1, 3, -1, 2, 0},
            {13, 0, 0, 3, 2, 1},
            {14, -13, -1, 2, 1, 0},
            {3, -1, 2, 3, -1, 3}
    };
    /** {@code getOffset()}. */
    static final int OFFSET = 3;
    /** Half-width of the part-state offset encoding on X and Z; the full tower range is -3..3. */
    static final int RADIUS = 3;
    /** Highest cell above the core, from {@code {14, -13, ...}}. */
    static final int HEIGHT = 14;
    /** {@code occupiedPositions} size for any facing: the five boxes minus their overlaps. */
    static final int VOLUME = 368;

    private CrackerLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits three blocks behind the clicked cell. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the five original boxes around the core, core first, duplicates removed. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        result.add(core);
        for (int[] dims : ALL_DIMENSIONS) addDims(result, core, dims, facing);
        return List.copyOf(result);
    }

    /**
     * {@code MultiblockHandlerXR.rotate}: the reference frame is facing south, the six values are
     * ordered up, down, north, south, west, east.
     */
    static int[] rotate(int[] dims, Direction facing) {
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

    /**
     * {@code TileEntityMachineCatalyticCracker.getPorts()}, core-relative and in declaration
     * order. {@code rot} is {@code dir.getRotation(UP)}, which is clockwise in 1.20 terms.
     */
    static List<Port> ports(BlockPos core, Direction facing) {
        Direction rot = facing.getClockWise();
        return List.of(
                new Port(core.relative(facing, 3).relative(rot, 1), facing),
                new Port(core.relative(facing, 3).relative(rot, -2), facing),
                new Port(core.relative(facing, -3).relative(rot, 1), facing.getOpposite()),
                new Port(core.relative(facing, -3).relative(rot, -2), facing.getOpposite()),
                new Port(core.relative(facing, 2).relative(rot, 2), rot),
                new Port(core.relative(facing, 2).relative(rot, -3), rot.getOpposite()),
                new Port(core.relative(facing, -2).relative(rot, 2), rot),
                new Port(core.relative(facing, -2).relative(rot, -3), rot.getOpposite()));
    }

    static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** The eight distinct port cells, in port order. */
    static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(8);
        for (Port port : ports(core, facing)) result.add(port.pos());
        return List.copyOf(result);
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be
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

    /** Port position plus the direction pointing away from the machine. */
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
