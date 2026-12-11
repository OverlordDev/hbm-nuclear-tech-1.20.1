package com.hbm.port.machine.ironfurnace;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MultiblockHandlerXR} dimensions {1, 0, 1, 0, 1, 0}
 * (U, D, N, S, W, E). The core sits at the front/east/south corner; the machine occupies the
 * 2 x 2 x 2 volume behind the core, i.e. towards {@link Direction#getOpposite()} and
 * {@link Direction#getClockWise()}, with the upper layer at y + 1.
 */
public final class IronFurnaceLayout {
    private IronFurnaceLayout() { }

    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction back = facing.getOpposite();
        Direction side = facing.getClockWise();
        List<BlockPos> result = new ArrayList<>(8);
        for (int y = 0; y <= 1; y++) for (int b = 0; b <= 1; b++) for (int s = 0; s <= 1; s++) {
            result.add(core.relative(back, b).relative(side, s).above(y));
        }
        return List.copyOf(result);
    }

    /** Signed distance of a part from the core along a horizontal machine axis. */
    public static int along(BlockPos delta, Direction direction) {
        return delta.getX() * direction.getStepX() + delta.getY() * direction.getStepY() + delta.getZ() * direction.getStepZ();
    }

    /** Mirrors MultiblockHandlerXR.checkSpace: every other block of the 2x2x2 volume must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core, Direction facing) {
        if (!facing.getAxis().isHorizontal()) return false;
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
