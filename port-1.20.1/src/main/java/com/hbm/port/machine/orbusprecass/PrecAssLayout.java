package com.hbm.port.machine.orbusprecass;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachinePrecAss}. It extends {@code MachineAssemblyMachine}, so it
 * keeps that class' {@code {2, 0, 1, 1, 1, 1}} dimensions and offset 1: a 3 x 3 x 3 volume with the
 * core in the middle of the footprint on the bottom layer, one block behind the clicked anchor.
 */
final class PrecAssLayout {
    /** {@code MachineAssemblyMachine.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    static final int OFFSET = 1;
    static final int RADIUS = 1;
    /** {@code getDimensions()[0]}: two blocks above the core layer. */
    static final int HEIGHT = 2;
    static final int VOLUME = 3 * 3 * 3;

    private PrecAssLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits one block behind the clicked block. */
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

    /** {@code TilePortShapes.assembler}: the eight cells of the core-level ring are the ports. */
    static boolean isPortOffset(int dx, int dy, int dz) {
        return dy == 0 && !(dx == RADIUS && dz == RADIUS);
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
}
