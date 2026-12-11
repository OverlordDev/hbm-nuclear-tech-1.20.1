package com.hbm.port.machine.oil;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineRefinery}.
 *
 * <p>{@code getDimensions()} is {@code {8, 0, 1, 1, 1, 1}} with placement offset 1: the core sits
 * one block behind the clicked anchor, the footprint is a 3 x 3 base and the tower rises eight
 * blocks above it, 81 cells in total. All four horizontal extents are 1, so
 * {@code MultiblockHandlerXR.rotate} leaves the box unchanged for every facing.</p>
 *
 * <p>The ports are {@code TilePortShapes.refinery(x, y, z)}: the four corners of the base layer,
 * each offering two outward directions (one per adjacent side). The original block rotates its
 * {@code getAllPorts} table through the facing for the {@code makeExtra} pass, but the corner set is
 * invariant under those rotations; only the direction pairs are permuted, and the tile's port list
 * is unrotated. The effective port cells are therefore the same four cells for every facing.</p>
 */
final class RefineryLayout {
    /** {@code MachineRefinery.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {8, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: eight blocks above the core layer. */
    static final int HEIGHT = 8;
    static final int VOLUME = 3 * 9 * 3;

    private RefineryLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked block. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 9 x 3 volume around the core, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    BlockPos pos = core.offset(x, y, z);
                    if (!pos.equals(core)) result.add(pos);
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * {@code TilePortShapes.refinery}, in its declaration order: the four base corners with their
     * two outward directions each, eight port definitions on four cells.
     */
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

    /** The four distinct port cells, in port order without duplicates. */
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
     * Port of {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be
     * replaceable. The anchor is skipped because the item is about to replace it.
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
