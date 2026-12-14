package com.hbm.port.machine.cyclotron;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachinePUREX}: {@code getDimensions()} is
 * {@code {4, 0, 2, 2, 2, 2}} with placement offset 2, so the core sits two blocks ahead of the
 * clicked anchor and the footprint is a 5 x 5 x 5 volume (125 cells) with the core at the bottom
 * centre.
 *
 * <p>Both horizontal extents are 2, so {@code MultiblockHandlerXR.rotate} returns the same box for
 * every facing. The sixteen connections are {@code TilePortShapes.purex}: the full outer ring of
 * the core level, with the four corners offering two directions each.</p>
 */
final class PurexLayout {
    /** {@code MachinePUREX.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {4, 0, 2, 2, 2, 2};
    /** {@code MachinePUREX.getOffset()}. */
    static final int OFFSET = 2;
    /** {@code getDimensions()[0]}: four blocks above the core. */
    static final int HEIGHT = 4;
    /** Horizontal half extent, identical on all four sides. */
    static final int RADIUS = 2;
    static final int VOLUME = 5 * 5 * 5;

    private PurexLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits {@code getOffset()} blocks ahead. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 5 x 5 x 5 volume around the core, core first. */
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

    /** {@code TilePortShapes.purex}, in its declaration order. */
    static List<CyclotronLayout.Port> ports(BlockPos core) {
        return List.of(
                new CyclotronLayout.Port(core.offset(2, 0, -1), List.of(Direction.EAST)),
                new CyclotronLayout.Port(core.offset(2, 0, 0), List.of(Direction.EAST)),
                new CyclotronLayout.Port(core.offset(2, 0, 1), List.of(Direction.EAST)),
                new CyclotronLayout.Port(core.offset(2, 0, 2), List.of(Direction.EAST, Direction.SOUTH)),
                new CyclotronLayout.Port(core.offset(1, 0, 2), List.of(Direction.SOUTH)),
                new CyclotronLayout.Port(core.offset(0, 0, 2), List.of(Direction.SOUTH)),
                new CyclotronLayout.Port(core.offset(-1, 0, 2), List.of(Direction.SOUTH)),
                new CyclotronLayout.Port(core.offset(-2, 0, 2), List.of(Direction.WEST, Direction.SOUTH)),
                new CyclotronLayout.Port(core.offset(-2, 0, 1), List.of(Direction.WEST)),
                new CyclotronLayout.Port(core.offset(-2, 0, 0), List.of(Direction.WEST)),
                new CyclotronLayout.Port(core.offset(-2, 0, -1), List.of(Direction.WEST)),
                new CyclotronLayout.Port(core.offset(-2, 0, -2), List.of(Direction.WEST, Direction.NORTH)),
                new CyclotronLayout.Port(core.offset(-1, 0, -2), List.of(Direction.NORTH)),
                new CyclotronLayout.Port(core.offset(0, 0, -2), List.of(Direction.NORTH)),
                new CyclotronLayout.Port(core.offset(1, 0, -2), List.of(Direction.NORTH)),
                new CyclotronLayout.Port(core.offset(2, 0, -2), List.of(Direction.EAST, Direction.NORTH)));
    }

    /** The sixteen distinct port cells, in port order. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(16);
        for (CyclotronLayout.Port port : ports(core)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** Port test on the part-state offsets: the whole outer ring of the core level. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        if (dy != 0) return false;
        return Math.abs(dx - RADIUS) == RADIUS || Math.abs(dz - RADIUS) == RADIUS;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
