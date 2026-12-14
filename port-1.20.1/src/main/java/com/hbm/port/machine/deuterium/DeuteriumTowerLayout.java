package com.hbm.port.machine.deuterium;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code DeuteriumTower}.
 *
 * <p>{@code getDimensions()} is {@code {9, 0, 1, 0, 0, 1}} with placement offset 0, so the clicked
 * block is the core and the body is a 2 x 10 x 3 volume of 40 cells. The original
 * {@code getAllPorts} table marks the four bottom cells as {@code makeExtra} ports; the tile's
 * {@code getPorts()} gives each of them two connections (the two outward horizontal faces), eight
 * in total. The rotation helper is {@code ForgeDirection.getRotation(DOWN)}, which is the
 * counter-clockwise horizontal rotation (north to west), i.e.
 * {@link Direction#getCounterClockWise()}.</p>
 */
public final class DeuteriumTowerLayout {
    /** {@code DeuteriumTower.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {9, 0, 1, 0, 0, 1};
    /** {@code DeuteriumTower.getOffset()}. */
    public static final int OFFSET = 0;
    /** The 2 x 10 x 3 body, core included. */
    public static final int VOLUME = 40;
    public static final int PORT_CELL_COUNT = 4;
    public static final int PORT_COUNT = 8;

    private DeuteriumTowerLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: offset 0 keeps the clicked block as the core. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor;
    }

    /** Every cell of the 2 x 10 x 3 body, core first. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        int[] rotated = rotate(DIMENSIONS, facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int y = 0; y <= rotated[0]; y++) {
            for (int x = -rotated[4]; x <= rotated[5]; x++) {
                for (int z = -rotated[2]; z <= rotated[3]; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    result.add(core.offset(x, y, z));
                }
            }
        }
        return List.copyOf(result);
    }

    /** The four {@code makeExtra} port cells of {@code TileEntityDeuteriumTower.getPorts}. */
    public static List<BlockPos> portCells(BlockPos core, Direction facing) {
        Direction rot = facing.getCounterClockWise();
        return List.of(
                core.relative(facing.getOpposite()),
                core.relative(facing.getOpposite()).relative(rot),
                core,
                core.relative(rot));
    }

    /** The eight port connections, in the original {@code getPorts()} declaration order. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction rot = facing.getCounterClockWise();
        BlockPos behind = core.relative(facing.getOpposite());
        BlockPos behindLeft = behind.relative(rot);
        BlockPos left = core.relative(rot);
        return List.of(
                new Port(behind, facing.getOpposite()),
                new Port(behind, rot.getOpposite()),
                new Port(behindLeft, facing.getOpposite()),
                new Port(behindLeft, rot),
                new Port(core, rot.getOpposite()),
                new Port(core, facing),
                new Port(left, facing),
                new Port(left, rot));
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor is replaceable. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Facing of an already placed core; north when it is missing. */
    public static Direction facingOf(Level level, BlockPos core) {
        if (level == null) return Direction.NORTH;
        var state = level.getBlockState(core);
        return state.hasProperty(DeuteriumTowerBlock.FACING) ? state.getValue(DeuteriumTowerBlock.FACING) : Direction.NORTH;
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
