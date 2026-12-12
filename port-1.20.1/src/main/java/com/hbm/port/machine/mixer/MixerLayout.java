package com.hbm.port.machine.mixer;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineMixer}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 0, 0, 0, 0}} with placement offset 0: the clicked
 * block becomes the core and the machine is a 1 x 3 x 1 column, the core plus two invisible
 * shells above it. Because every horizontal extent is zero, {@code MultiblockHandlerXR.rotate}
 * turns the box into the same column for every facing, so the footprint does not depend on the
 * placement rotation.</p>
 *
 * <p>The six connections are {@code TilePortShapes.mixer(x, y, z)}: the core offers east, west,
 * south, north and down, and the top shell offers up. Only the top cell carries a proxy entity
 * (the original {@code makeExtra} upgraded exactly the port cells); the core itself is the block
 * entity for the five core-level directions.</p>
 */
final class MixerLayout {
    /** {@code MachineMixer.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 0, 0, 0, 0};
    /** {@code getOffset()}: the clicked block is the core. */
    static final int OFFSET = 0;
    /** {@code getDimensions()[0]}: two shells above the core layer. */
    static final int HEIGHT = 2;
    static final int VOLUME = 3;

    private MixerLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy} with offset 0: the anchor is the core. */
    static BlockPos coreFromAnchor(BlockPos anchor) {
        return anchor;
    }

    /** The core and the two shells above it, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int dy = 1; dy <= HEIGHT; dy++) result.add(core.above(dy));
        return List.copyOf(result);
    }

    /** {@code TilePortShapes.mixer}, in its declaration order. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core, Direction.EAST),
                new Port(core, Direction.WEST),
                new Port(core, Direction.SOUTH),
                new Port(core, Direction.NORTH),
                new Port(core, Direction.DOWN),
                new Port(core.above(HEIGHT), Direction.UP));
    }

    /** The two distinct port cells: the core and the top shell. */
    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(2);
        for (Port port : ports(core)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** Port test on the part-state offset: only the top shell (dy 2) is a port. */
    static boolean isPortOffset(int dy) {
        return dy == HEIGHT;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor is replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Port position plus the direction pointing away from the machine. */
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
