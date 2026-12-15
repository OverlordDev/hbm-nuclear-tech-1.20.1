package com.hbm.port.machine.cyclotron;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineCyclotron}: {@code getDimensions()} is
 * {@code {2, 0, 2, 2, 2, 2}} with placement offset 2, so the core sits two blocks in front of the
 * clicked anchor and the footprint is a 5 x 3 x 5 volume (75 cells) with the core at the bottom
 * centre.
 *
 * <p>Both horizontal extents are 2, so {@code MultiblockHandlerXR.rotate} returns the same box for
 * every facing; only the port directions permute. The twelve connections are the ones built by
 * {@code TileEntityMachineCyclotron.getPorts()}, in declaration order.</p>
 */
public final class CyclotronLayout {
    /** {@code MachineCyclotron.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 2, 2, 2, 2};
    /** {@code MachineCyclotron.getOffset()}. */
    public static final int OFFSET = 2;
    /** {@code getDimensions()[0]}: two blocks above the core. */
    static final int HEIGHT = 2;
    /** Horizontal half extent, identical on all four sides. */
    static final int RADIUS = 2;
    static final int VOLUME = 5 * 3 * 5;

    private CyclotronLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits {@code getOffset()} blocks ahead. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 5 x 3 x 5 volume around the core, core first. */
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

    /** {@code TileEntityMachineCyclotron.getPorts()}, in its declaration order. */
    public static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(2, 0, -1), List.of(Direction.EAST)),
                new Port(core.offset(2, 0, 0), List.of(Direction.EAST)),
                new Port(core.offset(2, 0, 1), List.of(Direction.EAST)),
                new Port(core.offset(-2, 0, -1), List.of(Direction.WEST)),
                new Port(core.offset(-2, 0, 0), List.of(Direction.WEST)),
                new Port(core.offset(-2, 0, 1), List.of(Direction.WEST)),
                new Port(core.offset(-1, 0, 2), List.of(Direction.SOUTH)),
                new Port(core.offset(0, 0, 2), List.of(Direction.SOUTH)),
                new Port(core.offset(1, 0, 2), List.of(Direction.SOUTH)),
                new Port(core.offset(-1, 0, -2), List.of(Direction.NORTH)),
                new Port(core.offset(0, 0, -2), List.of(Direction.NORTH)),
                new Port(core.offset(1, 0, -2), List.of(Direction.NORTH)));
    }

    /** The twelve distinct port cells, in port order without duplicates. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(12);
        for (Port port : ports(core)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** Port test on the part-state offsets: the twelve ring cells of the core level. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        if (dy != 0) return false;
        int x = dx - RADIUS;
        int z = dz - RADIUS;
        return (Math.abs(x) == RADIUS && Math.abs(z) <= 1) || (Math.abs(z) == RADIUS && Math.abs(x) <= 1);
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

    /** Port position plus every direction the original {@code PortDef} offered from that cell. */
    public record Port(BlockPos pos, List<Direction> directions) {
        public Port {
            pos = pos.immutable();
            directions = List.copyOf(directions);
        }
    }
}
