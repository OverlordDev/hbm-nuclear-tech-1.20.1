package com.hbm.port.machine.chemical;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineChemicalPlant}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 1, 1, 1, 1}} with placement offset 1: the core sits
 * one block behind the clicked anchor and the footprint is a 3 x 3 x 3 volume, 27 cells in total.
 * Because every horizontal extent is 1, {@code MultiblockHandlerXR.rotate} turns the box into the
 * same cube for every facing; only the direction pairs of the ports are permuted.</p>
 *
 * <p>The twelve connections are {@code TilePortShapes.assembler(x, y, z)}: the eight cells of the
 * core-level ring, four of them offering two outward directions. As in the refinery port, the tile
 * port list is unrotated, and a rotated copy of the same ring contains the same eight cells, so the
 * effective port cells do not depend on the facing.</p>
 */
final class ChemicalPlantLayout {
    /** {@code MachineChemicalPlant.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: two blocks above the core layer. */
    static final int HEIGHT = 2;
    static final int VOLUME = 3 * 3 * 3;

    private ChemicalPlantLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked block. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 3 x 3 volume around the core, core first. */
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

    /** {@code TilePortShapes.assembler}, in its declaration order. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(-1, 0, -1), Direction.WEST),
                new Port(core.offset(-1, 0, -1), Direction.NORTH),
                new Port(core.offset(0, 0, -1), Direction.NORTH),
                new Port(core.offset(1, 0, -1), Direction.EAST),
                new Port(core.offset(1, 0, -1), Direction.NORTH),
                new Port(core.offset(1, 0, 0), Direction.EAST),
                new Port(core.offset(1, 0, 1), Direction.EAST),
                new Port(core.offset(1, 0, 1), Direction.SOUTH),
                new Port(core.offset(0, 0, 1), Direction.SOUTH),
                new Port(core.offset(-1, 0, 1), Direction.WEST),
                new Port(core.offset(-1, 0, 1), Direction.SOUTH),
                new Port(core.offset(-1, 0, 0), Direction.WEST));
    }

    /** The eight distinct port cells, in port order without duplicates. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(8);
        for (Port port : ports(core)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** Port test on the part-state offsets: the whole core-level ring is a port. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        return dy == 0 && !(dx == RADIUS && dz == RADIUS);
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
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
