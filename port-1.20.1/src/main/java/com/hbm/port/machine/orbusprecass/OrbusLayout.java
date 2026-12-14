package com.hbm.port.machine.orbusprecass;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineOrbus}.
 *
 * <p>{@code getDimensions()} is {@code {4, 0, 2, 1, 2, 1}} with placement offset 1. The six values
 * are up, down, north, south, west and east extents at facing south, so the volume is five blocks
 * tall and four by four on the floor, with the core off-centre: two cells behind it, one in front,
 * two to its left and one to its right. The long axis is the facing axis, exactly as
 * {@code MultiblockHandlerXR.rotate} lays it out for every horizontal facing.</p>
 */
final class OrbusLayout {
    /** {@code MachineOrbus.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {4, 0, 2, 1, 2, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int HEIGHT = 4;
    static final int BEHIND = 2;
    static final int FRONT = 1;
    static final int LEFT = 2;
    static final int RIGHT = 1;
    /** Part state bias for the horizontal offsets, which are negative on the behind/left side. */
    static final int BIAS_X = 2;
    static final int BIAS_Z = 2;
    /** Largest absolute horizontal offset on either axis; ±2 covers every facing. */
    static final int MAX_OFFSET = 2;
    static final int VOLUME = 4 * 5 * 4;

    private OrbusLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked block. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 4 x 5 x 4 volume, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        Direction lateral = facing.getCounterClockWise();
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int df = -BEHIND; df <= FRONT; df++) {
                for (int dl = -LEFT; dl <= RIGHT; dl++) {
                    BlockPos pos = core.relative(facing, df).relative(lateral, dl).above(dy);
                    if (!pos.equals(core)) result.add(pos);
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
