package com.hbm.port.machine.centrifuge;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MultiblockHandlerXR} dimensions {3, 0, 0, 0, 0, 0}
 * with placement offset 0: the clicked block is the core at the bottom and three invisible
 * parts fill the 1 x 4 x 1 volume above it.
 */
public final class CentrifugeLayout {
    private CentrifugeLayout() { }

    public static List<BlockPos> occupiedPositions(BlockPos core) {
        return List.of(core, core.above(1), core.above(2), core.above(3));
    }

    /** Mirrors MultiblockHandlerXR.checkSpace: the three part positions must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!pos.equals(core) && !level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
