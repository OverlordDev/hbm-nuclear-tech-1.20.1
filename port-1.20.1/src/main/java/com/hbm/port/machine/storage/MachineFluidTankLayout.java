package com.hbm.port.machine.storage;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineFluidTank}: {@code MultiblockHandlerXR}
 * dimensions {2, 0, 1, 1, 2, 2} with placement offset 1.
 *
 * <p>That is a 5 x 3 x 3 volume: the long axis is perpendicular to the facing direction, the
 * short horizontal axis is the facing axis (1 block in front of and 1 behind the core) and the
 * core sits in the middle of the footprint on the bottom layer. The block the item is used on is
 * the front-middle part one block towards the player; {@link #coreFromAnchor} turns it into the
 * core position exactly like {@code BlockDummyable.onBlockPlacedBy}.</p>
 */
public final class MachineFluidTankLayout {
    public static final int LATERAL_RADIUS = 2;
    public static final int DEPTH_RADIUS = 1;
    public static final int HEIGHT = 2;
    public static final int VOLUME = 5 * 3 * 3;

    private MachineFluidTankLayout() { }

    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** True when the long axis of the tank runs along X, i.e. the facing axis is Z. */
    public static boolean longAxisIsX(Direction facing) {
        return facing.getAxis() == Direction.Axis.Z;
    }

    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        boolean longX = longAxisIsX(facing);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int lateral = -LATERAL_RADIUS; lateral <= LATERAL_RADIUS; lateral++) {
                for (int depth = -DEPTH_RADIUS; depth <= DEPTH_RADIUS; depth++) {
                    int dx = longX ? lateral : depth;
                    int dz = longX ? depth : lateral;
                    result.add(core.offset(dx, dy, dz));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked
     * anchor must be replaceable. The anchor is the block the item will replace, so it is skipped
     * just like the original skips the just-placed block; the core is checked and must be free.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
