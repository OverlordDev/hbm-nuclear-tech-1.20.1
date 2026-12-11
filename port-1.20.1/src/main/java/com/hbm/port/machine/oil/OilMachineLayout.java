package com.hbm.port.machine.oil;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry shared by {@code MachineLiquefactor} and {@code MachineSolidifier}. Both are
 * {@code BlockDummyable} multiblocks with {@code getDimensions() == {3, 0, 1, 1, 1, 1}},
 * {@code getOffset() == 1} and the six ports of {@code TilePortShapes.liquefactor(x, y, z)}.
 *
 * <p>The footprint is a 3 x 4 x 3 box: one block in front of the clicked anchor (the core), three
 * above it and one to each side. It is square, so the occupied set does not rotate; only the core
 * offset from the clicked block and the invisible parts depend on the facing.</p>
 *
 * <p>The ports are absolute offsets from the core, independent of the facing, exactly like
 * {@code TileEntityMachineLiquefactor.getPorts()}: centre of the top layer (UP), the core block
 * itself (DOWN), the four lateral centre cells at one block above the core (EAST/WEST/SOUTH/NORTH).
 * The original block rotates its {@code getAllPorts} table through the facing, but that table is
 * symmetric around the core, so the resulting six world offsets are always these.</p>
 */
final class OilMachineLayout {
    /** {@code getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {3, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    static final int HEIGHT = 3;
    static final int VOLUME = 3 * 4 * 3;

    private OilMachineLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked block. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 4 x 3 volume around the core, core first. */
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

    /** {@code TilePortShapes.liquefactor}, in the original {@code getAllPorts} order. */
    static List<Port> ports(BlockPos core) {
        BlockPos middle = core.above();
        return List.of(
                new Port(core.above(HEIGHT), Direction.UP),
                new Port(core, Direction.DOWN),
                new Port(middle.east(), Direction.EAST),
                new Port(middle.west(), Direction.WEST),
                new Port(middle.south(), Direction.SOUTH),
                new Port(middle.north(), Direction.NORTH));
    }

    static boolean isPort(BlockPos core, BlockPos pos) {
        for (Port port : ports(core)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** Port test on the part-state offsets, without allocating the position list. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        int x = dx - RADIUS;
        int z = dz - RADIUS;
        if (dy == HEIGHT) return x == 0 && z == 0;
        if (dy == 1) return (Math.abs(x) == 1 && z == 0) || (x == 0 && Math.abs(z) == 1);
        return false;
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
