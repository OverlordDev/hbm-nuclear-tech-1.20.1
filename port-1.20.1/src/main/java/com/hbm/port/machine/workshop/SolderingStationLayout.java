package com.hbm.port.machine.workshop;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineSolderingStation}.
 *
 * <p>{@code getDimensions()} is {@code {0, 0, 1, 0, 1, 0}} with placement offset 0: the core is
 * the clicked block and the body is a flat 2 x 1 x 2 volume of four cells, extending one cell
 * north and one cell west of the core.</p>
 *
 * <p>The literal {@code getAllPorts} table is authored for a 2 x 2 square one cell east of that
 * body ({@code x = 0..1}, {@code z = -1..0}), which is the same inconsistency the original has:
 * {@code fillSpace} calls {@code makeExtra} on the two cells that are not part of the body, where
 * it no-ops. {@link #ports} keeps the table verbatim so the port records the original numbers;
 * {@link #occupiedPositions} is the actual body and every body cell carries a
 * {@code TileEntityProxyCombo().inventory().power().fluid()} in the original, so every body cell
 * is a proxy cell in the port. This is documented in {@code merge/workshops/NOTES.md}.</p>
 */
public final class SolderingStationLayout {
    /** {@code MachineSolderingStation.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {0, 0, 1, 0, 1, 0};
    /** {@code getOffset()}. */
    public static final int OFFSET = 0;
    /** The four cells of the body, core included. */
    public static final int VOLUME = 4;
    public static final int PORT_COUNT = 8;

    /** The literal {@code getAllPorts} table in the unrotated (south-facing) frame. */
    private static final int[][] PORT_TABLE = {
            {1, 0, 0, Direction.SOUTH.ordinal()},
            {0, 0, 0, Direction.SOUTH.ordinal()},
            {0, 0, -1, Direction.NORTH.ordinal()},
            {1, 0, -1, Direction.NORTH.ordinal()},
            {1, 0, 0, Direction.EAST.ordinal()},
            {1, 0, -1, Direction.EAST.ordinal()},
            {0, 0, 0, Direction.WEST.ordinal()},
            {0, 0, -1, Direction.WEST.ordinal()}
    };

    private SolderingStationLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: offset 0 puts the core on the clicked block. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor;
    }

    /** Every cell of the 2 x 1 x 2 body around the core, core first. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int x = -1; x <= 0; x++) {
            for (int z = -1; z <= 0; z++) {
                if (x == 0 && z == 0) continue;
                result.add(core.offset(rotate(new BlockPos(x, 0, z), facing)));
            }
        }
        return List.copyOf(result);
    }

    /** {@code MachineSolderingStation.getAllPorts}, in declaration order, rotated to the facing. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(PORT_COUNT);
        for (int[] entry : PORT_TABLE) {
            BlockPos pos = core.offset(rotate(new BlockPos(entry[0], entry[1], entry[2]), facing));
            result.add(new Port(pos, rotate(Direction.from3DDataValue(entry[3]), facing)));
        }
        return List.copyOf(result);
    }

    /** The four body cells; every one of them is a proxy cell, like the original combo proxies. */
    public static List<BlockPos> portCells(BlockPos core, Direction facing) {
        return occupiedPositions(core, facing);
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

    /** Facing of an already placed core; south when it is missing. */
    public static Direction facingOf(Level level, BlockPos core) {
        if (level == null) return Direction.SOUTH;
        var state = level.getBlockState(core);
        return state.hasProperty(SolderingStationBlock.FACING) ? state.getValue(SolderingStationBlock.FACING) : Direction.SOUTH;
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

    /** {@code BlockDummyable.rotatePorts} position rotation for a local offset. */
    public static BlockPos rotate(BlockPos local, Direction facing) {
        int x = local.getX();
        int z = local.getZ();
        return switch (facing) {
            case SOUTH -> new BlockPos(x, local.getY(), z);
            case NORTH -> new BlockPos(-x, local.getY(), -z);
            case EAST -> new BlockPos(z, local.getY(), -x);
            case WEST -> new BlockPos(-z, local.getY(), x);
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    /** {@code BlockDummyable.rotatePorts} direction rotation for a local normal. */
    public static Direction rotate(Direction dir, Direction facing) {
        if (dir.getAxis().isVertical()) return dir;
        BlockPos rotated = rotate(new BlockPos(dir.getStepX(), 0, dir.getStepZ()), facing);
        return Direction.fromDelta(rotated.getX(), 0, rotated.getZ());
    }

    /** Port position plus the direction pointing away from the machine. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
