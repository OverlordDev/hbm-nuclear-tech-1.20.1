package com.hbm.port.machine.solar;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineSolarBoiler}.
 *
 * <p>{@code MultiblockHandlerXR} dimensions are {@code {2, 0, 1, 1, 1, 1}} with placement offset
 * 1: a 3 x 3 x 3 volume with the core on the bottom layer. The footprint is square, so the set of
 * occupied positions does not rotate; only the front anchor and the block facing do. The clicked
 * block becomes the front-middle cell of the bottom layer, one block in front of the core, exactly
 * like {@code BlockDummyable.onBlockPlacedBy}.</p>
 *
 * <p>The original {@code getPorts()} returns {@code (x, y, z)} with {@code NEG_Y} and
 * {@code (x, y + 2, z)} with {@code POS_Y}; the first is the core itself (a node that connects
 * downward), the second is the top-centre cell, which {@code fillSpace} upgrades with
 * {@code makeExtra} to a fluid proxy. That is why only the top-centre shell carries a block
 * entity.</p>
 */
public final class SolarBoilerLayout {
    public static final int RADIUS = 1;
    public static final int HEIGHT = 2;
    public static final int VOLUME = 3 * 3 * 3;

    private SolarBoilerLayout() { }

    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 3 x 3 volume; rotation-invariant because the footprint is square. */
    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) result.add(core.offset(x, y, z));
            }
        }
        return List.copyOf(result);
    }

    /** The lower node (on the core, connecting down) and the upper node (top-centre, connecting up). */
    public static List<BlockPos> ports(BlockPos core) {
        return List.of(core, core.above(HEIGHT));
    }

    /** The only shell that the original turns into {@code TileEntityProxyCombo().fluid()}. */
    public static boolean isProxyPort(BlockPos core, BlockPos pos) {
        return pos.equals(core.above(HEIGHT));
    }

    /**
     * {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked anchor must
     * be replaceable. The core is checked; the anchor is skipped because the item is about to
     * replace it.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
