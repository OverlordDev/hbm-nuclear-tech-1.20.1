package com.hbm.port.machine.fluidutil;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachinePump}: {@code BlockDummyable} dimensions
 * {@code {3, 0, 1, 1, 1, 1}} with placement offset 1.
 *
 * <p>That is a 3 x 4 x 3 body on a square 3 x 3 footprint, so the occupied set is the same for
 * every horizontal facing; only the anchor moves. The clicked block becomes the front-middle cell
 * of the bottom layer, one block in front of the core.</p>
 *
 * <p>{@code MachinePump.getAllPorts} lists the four horizontal neighbours of the core on the
 * bottom layer. Those are exactly the four cells that {@code makeExtra} turns into a
 * {@code TileEntityProxyCombo}; the steam pump's proxy carries fluid only, the electric pump's
 * carries fluid and power.</p>
 */
public final class PumpLayout {
    /** {@code MachinePump.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {3, 0, 1, 1, 1, 1};
    /** {@code getDimensions()[0]}. */
    public static final int HEIGHT = 3;
    /** Horizontal radius of the 3 x 3 footprint. */
    public static final int RADIUS = 1;
    /** {@code MachinePump.getOffset()}. */
    public static final int OFFSET = 1;
    /** 3 x 4 x 3 cells, core included. */
    public static final int VOLUME = 3 * (HEIGHT + 1) * 3;

    private PumpLayout() { }

    /** {@code getDimensions()} in the original order. */
    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core is one block behind the clicked cell. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 3 x 4 x 3 volume, bottom layer first. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int depth = -RADIUS; depth <= RADIUS; depth++) {
                for (int lat = -RADIUS; lat <= RADIUS; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code getAllPorts}: the core's four horizontal neighbours on the bottom layer. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        return List.of(
                new Port(core.relative(lateral), lateral),
                new Port(core.relative(lateral.getOpposite()), lateral.getOpposite()),
                new Port(core.relative(facing), facing),
                new Port(core.relative(facing.getOpposite()), facing.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** Port position plus the direction pointing away from the machine. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the anchor must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
