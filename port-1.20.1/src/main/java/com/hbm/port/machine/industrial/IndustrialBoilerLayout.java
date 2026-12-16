package com.hbm.port.machine.industrial;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineHeatBoilerIndustrial}.
 *
 * <p>{@code getDimensions()} is {@code {4, 0, 1, 1, 1, 1}} with placement offset 1: the core sits
 * one block behind the clicked anchor on the bottom layer, the footprint is a 3 x 3 base and the
 * boiler rises four blocks above it, 45 cells in total. All four horizontal extents are 1, so
 * {@code MultiblockHandlerXR.rotate} leaves the box unchanged for every facing.</p>
 *
 * <p>The five port cells are the four lateral neighbours of the core and the centre of the top
 * layer, exactly the original {@code MachineHeatBoilerIndustrial.getAllPorts} table (rotating it by
 * the facing only permutes which direction each lateral port faces; the tile's own
 * {@code getPorts()} list uses the unrotated world directions).</p>
 */
public final class IndustrialBoilerLayout {
    /** {@code MachineHeatBoilerIndustrial.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {4, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: four blocks above the core layer. */
    static final int HEIGHT = 4;
    static final int VOLUME = 3 * 5 * 3;

    private IndustrialBoilerLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked block. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 5 x 3 volume around the core, core first. */
    public static List<BlockPos> occupiedPositions(BlockPos core) {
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

    /** {@code TileEntityHeatBoilerIndustrial.getPorts()}, in its declaration order. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(1, 0, 0), Direction.EAST),
                new Port(core.offset(-1, 0, 0), Direction.WEST),
                new Port(core.offset(0, 0, -1), Direction.NORTH),
                new Port(core.offset(0, 0, 1), Direction.SOUTH),
                new Port(core.above(HEIGHT), Direction.UP));
    }

    /** The five distinct port cells; every definition has its own cell. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(5);
        for (Port port : ports(core)) result.add(port.pos());
        return List.copyOf(result);
    }

    /** Port test on the part-state offsets, without allocating the position list. */
    public static boolean isPortOffset(int dx, int dy, int dz) {
        if (dy == HEIGHT) return dx == RADIUS && dz == RADIUS;
        return dy == 0 && (Math.abs(dx - RADIUS) == 1) != (Math.abs(dz - RADIUS) == 1);
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be
     * replaceable. The anchor is skipped because the item is about to replace it.
     */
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
