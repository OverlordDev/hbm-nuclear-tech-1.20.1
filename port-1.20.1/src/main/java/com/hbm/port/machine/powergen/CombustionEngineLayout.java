package com.hbm.port.machine.powergen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineCombustionEngine}: {@code MultiblockHandlerXR}
 * dimensions {@code {1, 0, 1, 0, 3, 2}} with placement offset 0.
 *
 * <p>The six numbers are up, down, north, south, west, east. In the machine frame the north/south
 * pair is the depth axis along {@code facing} (north = away from the placed block, south = toward
 * it) and the west/east pair is the lateral axis. The engine is therefore 2 blocks high, 2 blocks
 * deep ({@code -1..0} along the facing axis, so the core is the front layer and one layer sits
 * behind it) and 6 blocks wide ({@code -2..+3} along the clockwise lateral direction, i.e.
 * west 3 / east 2).
 *
 * <p>The four {@code getAllPorts} cells are verbatim the original table entries
 * {@code {1,0,0,SOUTH}}, {@code {-1,0,0,SOUTH}}, {@code {1,0,-1,NORTH}} and
 * {@code {-1,0,-1,NORTH}} rotated by the machine facing: two cells beside the core on its own
 * layer facing forward, two beside the core one layer behind facing backward. All four are shell
 * cells, exactly the cells {@code MachineCombustionEngine.fillSpace} upgraded with
 * {@code makeExtra} ({@code TileEntityProxyCombo().power().fluid()}).</p>
 */
public final class CombustionEngineLayout {
    /** {@code getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {1, 0, 1, 0, 3, 2};
    /** {@code dimensions[0]}: one layer above the core. */
    public static final int HEIGHT = 1;
    /** {@code dimensions[2]}: one layer behind the core. */
    public static final int BEHIND = 1;
    /** {@code dimensions[3]}: the core layer is the front layer. */
    public static final int FRONT = 0;
    /** {@code dimensions[4]}: lateral extent to the west, three cells. */
    public static final int WEST = 3;
    /** {@code dimensions[5]}: lateral extent to the east, two cells. */
    public static final int EAST = 2;
    /** {@code getOffset()}: the placed block becomes the core itself. */
    public static final int OFFSET = 0;
    /** 2 x 2 x 6 cells, core included. */
    public static final int VOLUME = (HEIGHT + 1) * (BEHIND + FRONT + 1) * (WEST + EAST + 1);
    /** Largest horizontal offset of any cell from the core, used to bias the part state. */
    public static final int BIAS = 3;

    private CombustionEngineLayout() { }

    /**
     * {@code ForgeDirection.getOrientation(meta).getRotation(UP)}: in 1.7.10 NORTH rotates to EAST,
     * which is {@link Direction#getClockWise()} in 1.20.1.
     */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** {@code BlockDummyable.onBlockPlacedBy} with {@code getOffset() == 0}: core == anchor. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor;
    }

    /** Every cell of the 2 x 2 x 6 volume, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int depth = -BEHIND; depth <= FRONT; depth++) {
                for (int lat = -EAST; lat <= WEST; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * {@code TileEntityMachineCombustionEngine.getPorts()}: core plus the lateral offset at the core
     * layer (outward face {@code facing}) and one layer behind (outward face {@code -facing}).
     */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(lateral), facing),
                new Port(core.relative(lateral.getOpposite()), facing),
                new Port(core.relative(facing, -1).relative(lateral), facing.getOpposite()),
                new Port(core.relative(facing, -1).relative(lateral.getOpposite()), facing.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the placed block must be replaceable. */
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
