package com.hbm.port.machine.fluidutil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the two original compressor multiblocks.
 *
 * <p>{@code MachineCompressor} uses dimensions {@code {2, 0, 1, 2, 1, 1}} with offset 2 plus the
 * two extra {@code MultiblockHandlerXR} volumes {@code {3, -3, 1, 1, 1, 1}} and
 * {@code {8, -4, 0, 0, 1, 1}}. The handler loop runs {@code b} from {@code y - dim[1]} to
 * {@code y + dim[0]}, so the negative down values shift those volumes upwards: the first is the
 * single 3 x 3 layer at {@code y+3} (the cap) and the second the 1 x 1 column from {@code y+4} to
 * {@code y+8} (the chimney). The main body extends two blocks in front of the core and one behind
 * it, because the dimension table is north/south and the facing rotation keeps the front on the
 * {@code dir} side; the clicked anchor is the front-middle cell of the bottom layer.</p>
 *
 * <p>{@code MachineCompressorCompact} uses dimensions {@code {2, 0, 1, 1, 3, 3}} with offset 1,
 * a 7 x 3 x 3 body. Its six ports are {@code TilePortShapes.condenser}: the two outer cells of the
 * lateral middle row and the four inner cells of the front and rear faces at height 1, the same
 * shape as the high-power condenser.</p>
 */
public final class CompressorLayout {
    /** {@code MachineCompressor.getDimensions()}. */
    public static final int[] NORMAL_DIMENSIONS = {2, 0, 1, 2, 1, 1};
    /** {@code MachineCompressor.getOffset()}. */
    public static final int NORMAL_OFFSET = 2;
    /** {@code MachineCompressorCompact.getDimensions()}. */
    public static final int[] COMPACT_DIMENSIONS = {2, 0, 1, 1, 3, 3};
    /** {@code MachineCompressorCompact.getOffset()}. */
    public static final int COMPACT_OFFSET = 1;
    /** {@code {3, -3, 1, 1, 1, 1}}: the 3 x 3 cap at core.y + 3. */
    public static final int CAP_HEIGHT = 3;
    /** {@code {8, -4, 0, 0, 1, 1}}: the chimney spans core.y + 4 .. core.y + 8. */
    public static final int CHIMNEY_FROM = 4;
    public static final int CHIMNEY_TO = 8;
    /** 3 x 3 x 7 body radius of the compact machine. */
    public static final int COMPACT_LATERAL_RADIUS = 3;
    public static final int COMPACT_DEPTH = 1;
    public static final int COMPACT_HEIGHT = 2;

    private CompressorLayout() { }

    public static int[] normalDimensions() {
        return NORMAL_DIMENSIONS.clone();
    }

    public static int[] compactDimensions() {
        return COMPACT_DIMENSIONS.clone();
    }

    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing, boolean compact) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), compact ? COMPACT_OFFSET : NORMAL_OFFSET);
    }

    /** The union of the main body, the cap layer and the chimney, core included. */
    public static List<BlockPos> normalOccupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        Set<BlockPos> result = new LinkedHashSet<>();
        // Main body: {2, 0, 1, 2, 1, 2} in facing terms -> front 2, back 1, lateral 1, height 2.
        for (int dy = 0; dy <= 2; dy++) {
            for (int depth = -1; depth <= 2; depth++) {
                for (int lat = -1; lat <= 1; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        // {3, -3, 1, 1, 1, 1}: one 3 x 3 layer three above the core.
        for (int lat = -1; lat <= 1; lat++) {
            for (int depth = -1; depth <= 1; depth++) {
                result.add(core.relative(facing, depth).relative(lateral, lat).above(CAP_HEIGHT));
            }
        }
        // {8, -4, 0, 0, 1, 1}: the 1 x 1 chimney from y+4 to y+8.
        for (int dy = CHIMNEY_FROM; dy <= CHIMNEY_TO; dy++) result.add(core.above(dy));
        return List.copyOf(result);
    }

    public static List<BlockPos> compactOccupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        List<BlockPos> result = new ArrayList<>(3 * 7 * 3);
        for (int dy = 0; dy <= COMPACT_HEIGHT; dy++) {
            for (int depth = -COMPACT_DEPTH; depth <= COMPACT_DEPTH; depth++) {
                for (int lat = -COMPACT_LATERAL_RADIUS; lat <= COMPACT_LATERAL_RADIUS; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code TileEntityMachineCompressor.getPorts()}: behind and both lateral cells at y0. */
    public static List<Port> normalPorts(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        return List.of(
                new Port(core.relative(lateral), lateral),
                new Port(core.relative(lateral.getOpposite()), lateral.getOpposite()),
                new Port(core.relative(facing.getOpposite()), facing.getOpposite()));
    }

    /** {@code TilePortShapes.condenser}: six cells at height 1. */
    public static List<Port> compactPorts(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        return List.of(
                new Port(core.relative(lateral, COMPACT_LATERAL_RADIUS).above(1), lateral),
                new Port(core.relative(lateral, -COMPACT_LATERAL_RADIUS).above(1), lateral.getOpposite()),
                new Port(core.relative(facing, 1).relative(lateral).above(1), facing),
                new Port(core.relative(facing, 1).relative(lateral.getOpposite()).above(1), facing),
                new Port(core.relative(facing, -1).relative(lateral).above(1), facing.getOpposite()),
                new Port(core.relative(facing, -1).relative(lateral.getOpposite()).above(1), facing.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos, boolean compact) {
        for (Port port : compact ? compactPorts(core, facing) : normalPorts(core, facing)) {
            if (port.pos().equals(pos)) return true;
        }
        return false;
    }

    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the anchor must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing, boolean compact) {
        List<BlockPos> occupied = compact ? compactOccupiedPositions(core, facing) : normalOccupiedPositions(core, facing);
        for (BlockPos pos : occupied) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
