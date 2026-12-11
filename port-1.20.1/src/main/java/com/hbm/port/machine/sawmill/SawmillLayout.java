package com.hbm.port.machine.sawmill;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MultiblockHandlerXR} dimensions {1, 0, 1, 1, 1, 1}
 * with placement offset 1: the core sits in the middle of a 3 x 2 x 3 volume and the block the
 * item was used on becomes the front-middle part, one block towards the player.
 */
public final class SawmillLayout {
    private SawmillLayout() { }

    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(18);
        for (int y = 0; y <= 1; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) result.add(core.offset(x, y, z));
        return List.copyOf(result);
    }

    /**
     * MachineSawmill.getAllPorts: the four horizontal neighbours of the core are upgraded to
     * inventory proxies. Rotating the set by the facing leaves it unchanged.
     */
    public static List<BlockPos> ports(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(4);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (isPortOffset(x, 0, z)) result.add(core.offset(x, 0, z));
        }
        return List.copyOf(result);
    }

    /** Port test on the dummy state offsets, without allocating the position list. */
    public static boolean isPortOffset(int dx, int dy, int dz) {
        return dy == 0 && Math.abs(dx) + Math.abs(dz) == 1;
    }

    /** Mirrors MultiblockHandlerXR.checkSpace: every part position must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!pos.equals(core) && !level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
