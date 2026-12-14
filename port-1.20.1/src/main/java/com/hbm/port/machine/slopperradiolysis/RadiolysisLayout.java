package com.hbm.port.machine.slopperradiolysis;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of {@code MachineRadiolysis}.
 *
 * <p>The original {@code getDimensions()} is {@code {2, 0, 1, 1, 1, 1}} with placement offset 0:
 * the clicked block is the core and the machine is a 3 x 3 x 3 cube around it. The four block ports
 * are {@code getAllPorts}: the four core-level side cells, each facing outward, which is also the
 * {@code TilePortShapes.flare} table used by the tile entity.</p>
 */
final class RadiolysisLayout {
    /** {@code MachineRadiolysis.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 1, 1, 1, 1};
    static final int OFFSET = 0;
    static final int RADIUS = 1;
    static final int HEIGHT = 2;
    static final int VOLUME = 3 * 3 * 3;

    private RadiolysisLayout() { }

    /** {@code getOffset() == 0}, so the clicked block is already the core. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor;
    }

    /** Every cell of the 3 x 3 x 3 cube, core first. */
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

    /** {@code MachineRadiolysis.getAllPorts} and {@code TilePortShapes.flare}, in that order. */
    static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.relative(Direction.NORTH, 1), Direction.NORTH),
                new Port(core.relative(Direction.EAST, 1), Direction.EAST),
                new Port(core.relative(Direction.SOUTH, 1), Direction.SOUTH),
                new Port(core.relative(Direction.WEST, 1), Direction.WEST));
    }

    static List<BlockPos> portPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(4);
        for (Port port : ports(core)) result.add(port.pos());
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace} with offset 0: every cell except the core is replaceable. */
    static boolean canPlace(Level level, BlockPos core) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) return false;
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
