package com.hbm.port.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Placement geometry for the original 3 x 7 x 3 blast furnace. */
public final class BlastFurnaceLayout {
    private BlastFurnaceLayout() { }

    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }
    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(63);
        for (int y = 0; y <= 6; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            result.add(core.offset(x, y, z));
        }
        return List.copyOf(result);
    }
    public static List<BlockPos> ports(BlockPos core, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return List.of(core.east(), core.west(), core.south(), core.north(),
                core.relative(facing).above(3), core.relative(facing).above(5), core.above(6));
    }
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!pos.equals(anchor) && !level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
