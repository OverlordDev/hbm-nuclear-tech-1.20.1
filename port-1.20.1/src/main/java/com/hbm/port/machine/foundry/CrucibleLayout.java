package com.hbm.port.machine.foundry;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Placement geometry of {@code MachineCrucible}: 3 x 3 x 2 with the core at the centre bottom. */
public final class CrucibleLayout {
    private CrucibleLayout() { }

    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> positions = new ArrayList<>(18);
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) positions.add(core.offset(x, y, z));
            }
        }
        return List.copyOf(positions);
    }

    public static boolean isCoreOffset(int dx, int dy, int dz) { return dx == 1 && dy == 0 && dz == 1; }

    public static boolean canPlace(Level level, BlockPos core) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!pos.equals(core) && !level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
