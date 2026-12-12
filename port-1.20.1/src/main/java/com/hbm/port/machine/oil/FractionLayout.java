package com.hbm.port.machine.oil;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineFractionTower}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 1, 1, 1, 1}} with placement offset 1: a
 * 3 x 3 x 3 volume whose core sits on the bottom layer, one block in front of the clicked anchor.
 * All four horizontal extents are 1, so the occupied set is the same for every facing; only the
 * anchor cell and the stored facing rotate.</p>
 *
 * <p>The four ports are {@code TilePortShapes.flare(x, y, z)}: the edge-centre cells of the bottom
 * layer, each with one outward direction. They are the cells that {@code fillSpace} upgrades with
 * {@code makeExtra}, i.e. the four {@code TileEntityProxyCombo(false, false, true)} fluid proxies.
 * The same cells are listed by {@code MachineFractionTower.getAllPorts}, whose rotation leaves the
 * set unchanged.</p>
 */
final class FractionLayout {
    /** {@code MachineFractionTower.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: two blocks above the core layer. */
    static final int HEIGHT = 2;
    static final int VOLUME = 3 * 3 * 3;

    private FractionLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block in front of the clicked cell. */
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

    /** {@code TilePortShapes.flare}, in its declaration order: north, east, south, west. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(0, 0, -1), Direction.NORTH),
                new Port(core.offset(1, 0, 0), Direction.EAST),
                new Port(core.offset(0, 0, 1), Direction.SOUTH),
                new Port(core.offset(-1, 0, 0), Direction.WEST));
    }

    /** The four distinct port cells, in port order. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Port port : ports(core)) result.add(port.pos());
        return List.copyOf(result);
    }

    /**
     * Port test on the part-state offsets, which are biased by {@link #RADIUS} on X/Z: the four
     * edge centres of the bottom layer.
     */
    static boolean isPortOffset(int dx, int dy, int dz) {
        if (dy != 0) return false;
        return (dx == RADIUS && (dz == RADIUS - 1 || dz == RADIUS + 1))
                || (dz == RADIUS && (dx == RADIUS - 1 || dx == RADIUS + 1));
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
