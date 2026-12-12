package com.hbm.port.machine.workshop;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineRotaryFurnace}.
 *
 * <p>{@code getDimensions()} is {@code {4, 0, 1, 1, 2, 2}} with placement offset 1: the core sits
 * one block behind the clicked anchor and the body is a 5 x 5 x 3 volume of 75 cells, two cells
 * west/east, one cell north/south and four cells above the core.</p>
 *
 * <p>The nine {@code getAllPorts} entries are kept verbatim; they are also the union of the tile's
 * steam ports ({@code core - dir - rot*1}, {@code core - dir - rot*2}),
 * fluid ports ({@code core + dir + rot*2}, {@code core - dir + rot*2}) and the smoke port
 * ({@code core + rot, y + 4}) when {@code rot = dir.getRotation(DOWN)}. The eight distinct cells
 * carry the fluid proxy in the port, mirroring the original {@code TileEntityProxyCombo}
 * inventory/fluid shells.</p>
 */
public final class RotaryFurnaceLayout {
    /** {@code MachineRotaryFurnace.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {4, 0, 1, 1, 2, 2};
    /** {@code getOffset()}. */
    public static final int OFFSET = 1;
    /** The 5 x 5 x 3 body, core included. */
    public static final int VOLUME = 75;
    public static final int PORT_COUNT = 9;
    public static final int PORT_CELL_COUNT = 8;

    /** The literal {@code getAllPorts} table in the unrotated (south-facing) frame. */
    private static final int[][] PORT_TABLE = {
            {-2, 0, -1, Direction.NORTH.ordinal()},
            {-1, 0, -1, Direction.NORTH.ordinal()},
            {0, 0, -1, Direction.NORTH.ordinal()},
            {1, 0, -1, Direction.NORTH.ordinal()},
            {2, 0, -1, Direction.NORTH.ordinal()},
            {-1, 4, 0, Direction.UP.ordinal()},
            {-2, 0, -1, Direction.WEST.ordinal()},
            {-2, 0, 1, Direction.WEST.ordinal()},
            {-1, 0, 1, Direction.SOUTH.ordinal()}
    };

    private RotaryFurnaceLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: offset 1 puts the core one block behind the anchor. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 5 x 5 x 3 body around the core, core first. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int y = 0; y <= 4; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    result.add(core.offset(rotate(new BlockPos(x, y, z), facing)));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code MachineRotaryFurnace.getAllPorts}, in declaration order, rotated to the facing. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(PORT_COUNT);
        for (int[] entry : PORT_TABLE) {
            BlockPos pos = core.offset(rotate(new BlockPos(entry[0], entry[1], entry[2]), facing));
            result.add(new Port(pos, rotate(Direction.from3DDataValue(entry[3]), facing)));
        }
        return List.copyOf(result);
    }

    /** The eight distinct cells of the port table. */
    public static List<BlockPos> portCells(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(PORT_CELL_COUNT);
        for (Port port : ports(core, facing)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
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
        return state.hasProperty(RotaryFurnaceBlock.FACING) ? state.getValue(RotaryFurnaceBlock.FACING) : Direction.SOUTH;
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
