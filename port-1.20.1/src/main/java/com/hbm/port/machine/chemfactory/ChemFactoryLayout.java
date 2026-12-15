package com.hbm.port.machine.chemfactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineChemicalFactory}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 2, 2, 2, 2}} with placement offset 2: the core sits
 * two blocks behind the clicked anchor and the footprint is a 5 x 3 x 5 volume, 75 cells in total.
 * Every horizontal extent is 2, so {@code MultiblockHandlerXR.rotate} turns the box into the same
 * volume for every facing; only the direction pairs of the ports are permuted.</p>
 *
 * <p>The thirty connections are {@code MachineChemicalFactory.getAllPorts}: the whole core-level
 * ring (16 cells, each corner offering two directions) plus the two roof edges at {@code y + 2}
 * (10 cells). Rotation is the original {@code BlockDummyable.rotatePorts} basis
 * {@code local(x, z) = x * rot + z * facing} with {@code rot = facing.getRotation(UP)}; because the
 * roof edges are two parallel lines, the resulting cell set is the same for either handedness of
 * that helper, which is why only the cell set is asserted.</p>
 */
public final class ChemFactoryLayout {
    /** {@code MachineChemicalFactory.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 2, 2, 2, 2};
    /** {@code getOffset()}. */
    static final int OFFSET = 2;
    static final int RADIUS = 2;
    /** {@code getDimensions()[0]}: two blocks above the core layer. */
    static final int HEIGHT = 2;
    static final int VOLUME = 5 * 3 * 5;

    /** The original port list, core relative: x, y, z and the outward face ordinal of the original. */
    private static final int[][] PORT_DEFINITIONS = {
            {-2, 0, -2, 4}, {-2, 0, -2, 2}, {-1, 0, -2, 2}, {0, 0, -2, 2}, {1, 0, -2, 2},
            {2, 0, -2, 2}, {2, 0, -2, 5}, {-2, 0, -1, 4}, {2, 0, -1, 5}, {-2, 0, 0, 4},
            {2, 0, 0, 5}, {-2, 0, 1, 4}, {2, 0, 1, 5}, {-2, 0, 2, 4}, {-2, 0, 2, 3},
            {-1, 0, 2, 3}, {0, 0, 2, 3}, {1, 0, 2, 3}, {2, 0, 2, 3}, {2, 0, 2, 5},
            {-2, 2, -2, 1}, {-2, 2, -1, 1}, {-2, 2, 0, 1}, {-2, 2, 1, 1}, {-2, 2, 2, 1},
            {2, 2, -2, 1}, {2, 2, -1, 1}, {2, 2, 0, 1}, {2, 2, 1, 1}, {2, 2, 2, 1}
    };

    private ChemFactoryLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits {@code OFFSET} blocks behind the click. */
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

    /** {@code MachineChemicalFactory.getAllPorts}, rotated into the placed facing. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction rot = rotation(facing);
        List<Port> result = new ArrayList<>(PORT_DEFINITIONS.length);
        for (int[] port : PORT_DEFINITIONS) {
            int x = port[0] * rot.getStepX() + port[2] * facing.getStepX();
            int z = port[0] * rot.getStepZ() + port[2] * facing.getStepZ();
            Direction face = face(port[3]);
            int faceX = face.getStepX() * rot.getStepX() + face.getStepZ() * facing.getStepX();
            int faceZ = face.getStepX() * rot.getStepZ() + face.getStepZ() * facing.getStepZ();
            result.add(new Port(core.offset(x, port[1], z), direction(faceX, face.getStepY(), faceZ)));
        }
        return List.copyOf(result);
    }

    /** The distinct port cells of the rotated list, in declaration order. */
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

    /** The original {@code ForgeDirection} ordinals: 0 = down, 1 = up, 2 = north, 3 = south, 4 = west, 5 = east. */
    private static Direction face(int ordinal) {
        return switch (ordinal) {
            case 1 -> Direction.UP;
            case 2 -> Direction.NORTH;
            case 3 -> Direction.SOUTH;
            case 4 -> Direction.WEST;
            case 5 -> Direction.EAST;
            default -> Direction.DOWN;
        };
    }

    private static Direction direction(int x, int y, int z) {
        for (Direction direction : Direction.values()) {
            if (direction.getStepX() == x && direction.getStepY() == y && direction.getStepZ() == z) return direction;
        }
        return Direction.UP;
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

    /** Port position plus the direction pointing away from the machine. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
