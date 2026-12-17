package com.hbm.port.machine.annihilator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineAnnihilator}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 4, 4, 1, 1}} with placement offset 4: the core sits
 * four blocks behind the clicked anchor and the main volume is 3 wide, 3 tall and 9 long along the
 * facing axis. {@code getAllDimensions()} adds the second original box {@code {8, -2, 1, 1, 1, 1}}
 * centred three blocks behind the core; that column is 3 x 11 x 3 and rises six blocks above the
 * main box (it is the annihilator's chimney). The union covers 135 cells.</p>
 *
 * <p>{@code getAllPorts} are three {@code makeExtra} cells, core relative: the two front corners at
 * {@code facing * 3 +/- lateral} and the clicked anchor itself at {@code facing * 4}. They are
 * {@code TileEntityProxyCombo().inventory().fluid()} in the original, so the machine has no power
 * connection at all.</p>
 */
final class AnnihilatorLayout {
    /** {@code MachineAnnihilator.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 4, 4, 1, 1};
    /** {@code MachineAnnihilator.getOffset()}. */
    static final int OFFSET = 4;
    /** The original second {@code MultiblockHandlerXR} box {@code {8, -2, 1, 1, 1, 1}}. */
    static final int[] EXTRA_DIMENSIONS = {8, -2, 1, 1, 1, 1};
    /** The second box is centred at {@code core - 3 * facing}. */
    static final int EXTRA_BACK = 3;
    static final int ALONG = 4;
    static final int LATERAL = 1;
    static final int HEIGHT = 2;
    /** Bias of the part blocks' DY property; kept so parts of existing worlds still find their core. */
    static final int EXTRA_DOWN = 2;
    /** The negative "down" of the original box: the chimney starts two blocks above the core. */
    static final int EXTRA_FROM = 2;
    static final int EXTRA_UP = 8;
    /** {@code 3*3*9 + 3*7*3 - 3*1*3}. */
    static final int VOLUME = 135;

    private AnnihilatorLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits {@code OFFSET} blocks behind the click. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** The union of both original boxes, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = rotation(facing);
        Set<BlockPos> seen = new HashSet<>(VOLUME * 2);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        seen.add(core);

        for (int along = -ALONG; along <= ALONG; along++) {
            for (int side = -LATERAL; side <= LATERAL; side++) {
                for (int y = 0; y <= HEIGHT; y++) {
                    BlockPos pos = core.relative(facing, along).relative(lateral, side).offset(0, y, 0);
                    if (seen.add(pos)) result.add(pos);
                }
            }
        }

        BlockPos chimney = core.relative(facing, -EXTRA_BACK);
        for (int y = EXTRA_FROM; y <= EXTRA_UP; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos pos = chimney.offset(x, y, z);
                    if (seen.add(pos)) result.add(pos);
                }
            }
        }

        return List.copyOf(result);
    }

    /** {@code MachineAnnihilator.getAllPorts}, rotated into the placed facing. */
    static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = rotation(facing);
        return List.of(
                new Port(core.relative(facing, 3).relative(lateral, 1), lateral),
                new Port(core.relative(facing, 3).relative(lateral, -1), lateral.getOpposite()),
                new Port(core.relative(facing, ALONG), facing));
    }

    static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        for (Port port : ports(core, facing)) result.add(port.pos());
        return List.copyOf(result);
    }

    /** {@code ForgeDirection.getRotation(UP)}: north -> west -> south -> east -> north. */
    private static Direction rotation(Direction facing) {
        return switch (facing) {
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case SOUTH -> Direction.EAST;
            case EAST -> Direction.NORTH;
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be replaceable. */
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
