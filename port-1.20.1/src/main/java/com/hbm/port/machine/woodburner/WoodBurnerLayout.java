package com.hbm.port.machine.woodburner;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MultiblockHandlerXR} dimensions {1, 0, 1, 0, 1, 0}
 * with placement offset 0: the core sits in the middle of a 3 x 1 x 3 volume and is the block
 * the item was used on. The two {@code getAllPorts} positions rotate with the facing; they are
 * the back-middle part and its clockwise neighbour, because the cores of the original store the
 * front direction (toward the player) and the ports sit opposite it.
 */
public final class WoodBurnerLayout {
    private WoodBurnerLayout() { }

    /** Offset 0 means the clicked block is the core. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor;
    }

    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(9);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) result.add(core.offset(x, 0, z));
        return List.copyOf(result);
    }

    /** MachineWoodBurner.getAllPorts rotated by the facing: back-middle and back-clockwise. */
    public static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        BlockPos back = core.relative(facing.getOpposite());
        return List.of(back, back.relative(facing.getClockWise()));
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
