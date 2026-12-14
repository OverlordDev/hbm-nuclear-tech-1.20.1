package com.hbm.port.machine.mininglaser;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineMiningLaser}: {@code getDimensions()} is
 * {@code {1, 1, 1, 1, 1, 1}} with placement offset 0 and height offset -1, so the core sits one
 * block below the clicked anchor and the footprint is a 3 x 3 x 3 volume (27 cells) centred on the
 * core.
 *
 * <p>{@code getAllPorts} marks five cells as {@code makeExtra} proxies: the four horizontal
 * neighbours of the core and the cell above it. The four side cells are
 * {@code TileEntityProxyCombo().inventory().fluid()} (meta 8..11), the top cell is
 * {@code TileEntityProxyEnergy} (meta 7). The side connections are exactly
 * {@code TilePortShapes.flare}, which the original also uses for the fluid send points; the top
 * connection is the single {@code POS_Y} power port.</p>
 */
final class MiningLaserLayout {
    /** {@code MachineMiningLaser.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {1, 1, 1, 1, 1, 1};
    /** {@code MachineMiningLaser.getOffset()}. */
    static final int OFFSET = 0;
    /** {@code MachineMiningLaser.getHeightOffset()}: the core is one below the anchor. */
    static final int HEIGHT_OFFSET = -1;
    /** Horizontal half extent: the 3 x 3 core level. */
    static final int RADIUS = 1;
    static final int VOLUME = 27;

    private MiningLaserLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: {@code y += getHeightOffset()} before the core is set. */
    static BlockPos coreFromAnchor(BlockPos anchor) {
        return anchor.below();
    }

    /** Every cell of the 3 x 3 x 3 volume around the core, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos pos = core.offset(x, y, z);
                    if (!pos.equals(core)) result.add(pos);
                }
            }
        }
        return List.copyOf(result);
    }

    /** The five {@code makeExtra} cells, in {@code TilePortShapes.flare} order plus the top port. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(0, 0, -1), Direction.NORTH, PortType.COMBO),
                new Port(core.offset(1, 0, 0), Direction.EAST, PortType.COMBO),
                new Port(core.offset(0, 0, 1), Direction.SOUTH, PortType.COMBO),
                new Port(core.offset(-1, 0, 0), Direction.WEST, PortType.COMBO),
                new Port(core.offset(0, 1, 0), Direction.UP, PortType.ENERGY));
    }

    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(5);
        for (Port port : ports(core)) result.add(port.pos());
        return List.copyOf(result);
    }

    /**
     * Port type for a part-state offset, where {@code dx/dy/dz} are the core-relative offsets
     * biased by one (the three part-state coordinates). {@code null} means a plain shell.
     */
    @Nullable
    static PortType portType(int dx, int dy, int dz) {
        if (dy == 2 && dx == 1 && dz == 1) return PortType.ENERGY;
        if (dy == 1 && ((dx == 0 && dz == 1) || (dx == 2 && dz == 1) || (dx == 1 && dz == 0) || (dx == 1 && dz == 2))) {
            return PortType.COMBO;
        }
        return null;
    }

    static boolean isPortOffset(int dx, int dy, int dz) {
        return portType(dx, dy, dz) != null;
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

    enum PortType { ENERGY, COMBO }

    /** Port position, the direction the original {@code PortDef} exposed, and the proxy kind. */
    record Port(BlockPos pos, Direction direction, PortType type) {
        Port {
            pos = pos.immutable();
        }
    }
}
