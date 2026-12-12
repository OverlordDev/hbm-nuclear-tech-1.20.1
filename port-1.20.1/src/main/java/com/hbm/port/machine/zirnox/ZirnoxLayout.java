package com.hbm.port.machine.zirnox;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code ReactorZirnox} ({@code machine_zirnox}).
 *
 * <p>The original {@code BlockDummyable} dimensions are {1, 0, 2, 2, 2, 2} with placement offset
 * 2, so the core sits on the bottom layer of a 5 x 5 footprint, two blocks behind the clicked
 * anchor. The three {@code getAllDimensions} extras are filled around it:</p>
 *
 * <ul>
 *   <li>{4, -2, 1, 1, 1, 1}: a 3 x 3 tower from y+2 to y+4 (negative "down" means the volume starts
 *       above the core);</li>
 *   <li>{4, -2, 0, 0, 2, -2} and {4, -2, 0, 0, -2, 2}: one three-high arm at each lateral side,
 *       two blocks out from the core.</li>
 * </ul>
 *
 * <p>That is 50 base cells, 27 tower cells and 6 arm cells, 83 unique blocks. The original
 * {@code getAllPorts} table has five cells: the two lateral faces one and three blocks above the
 * core and the tower top. The core's own {@code getPorts()} returns only the four lateral cells;
 * the top cell exists as a proxy in the original but is not one of the reactor's fluid ports, so
 * {@link com.hbm.port.machine.zirnox.ZirnoxEntity#canConnect} refuses the UP side.</p>
 */
public final class ZirnoxLayout {
    /** {@code getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {1, 0, 2, 2, 2, 2};
    /** {@code getAllDimensions()} extras, in the original orientation (facing south). */
    public static final int[][] EXTRA_DIMENSIONS = {
            {4, -2, 1, 1, 1, 1},
            {4, -2, 0, 0, 2, -2},
            {4, -2, 0, 0, -2, 2}
    };
    /** {@code getOffset()}. */
    public static final int OFFSET = 2;
    /** {@code dimensions[0]}: the tower reaches four blocks above the core. */
    public static final int HEIGHT = 4;
    /** Lateral half-width of the base. */
    public static final int RADIUS = 2;
    /** 5 x 5 base, 3 x 3 tower, two 3-cell arms. */
    public static final int VOLUME = 83;

    private ZirnoxLayout() { }

    /** {@code getDimensions()}. */
    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    /** {@code getAllDimensions()}. */
    public static int[][] allDimensions() {
        int[][] copy = new int[EXTRA_DIMENSIONS.length + 1][];
        copy[0] = dimensions();
        for (int i = 0; i < EXTRA_DIMENSIONS.length; i++) copy[i + 1] = EXTRA_DIMENSIONS[i].clone();
        return copy;
    }

    /** {@code getOffset()}. */
    public static int offset() {
        return OFFSET;
    }

    /**
     * {@code ForgeDirection.getOrientation(meta - BlockDummyable.offset).getRotation(UP)}: in
     * 1.7.10 NORTH rotates to EAST, which is {@link Direction#getClockWise()} in 1.20.1.
     */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = clicked anchor - offset * facing. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the multiblock, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= 1; y++) {
            for (int lat = -RADIUS; lat <= RADIUS; lat++) {
                for (int depth = -RADIUS; depth <= RADIUS; depth++) {
                    result.add(core.relative(lateral, lat).relative(facing, depth).above(y));
                }
            }
        }
        for (int y = 2; y <= HEIGHT; y++) {
            for (int lat = -1; lat <= 1; lat++) {
                for (int depth = -1; depth <= 1; depth++) {
                    result.add(core.relative(lateral, lat).relative(facing, depth).above(y));
                }
            }
        }
        for (int y = 2; y <= HEIGHT; y++) {
            result.add(core.relative(lateral, RADIUS).above(y));
            result.add(core.relative(lateral, -RADIUS).above(y));
        }
        return List.copyOf(result);
    }

    /**
     * {@code BlockDummyable.getAllPorts(dir)} plus {@code TileEntityReactorZirnox.getPorts()}:
     * four lateral cells and the tower top, with the outward direction of each face.
     */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(lateral, RADIUS).above(1), lateral),
                new Port(core.relative(lateral, RADIUS).above(3), lateral),
                new Port(core.relative(lateral, -RADIUS).above(1), lateral.getOpposite()),
                new Port(core.relative(lateral, -RADIUS).above(3), lateral.getOpposite()),
                new Port(core.above(HEIGHT), Direction.UP)
        );
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /**
     * {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked anchor
     * must be replaceable. The anchor is skipped because the item is about to replace it; the core
     * is checked and must be free.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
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
