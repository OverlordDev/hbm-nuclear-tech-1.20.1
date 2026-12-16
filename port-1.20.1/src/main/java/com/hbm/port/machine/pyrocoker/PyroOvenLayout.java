package com.hbm.port.machine.pyrocoker;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachinePyroOven}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 3, 3, 2, 2}} with placement offset 3: the core sits
 * three blocks behind the clicked anchor, the footprint is a 5 x 7 base and the box is three blocks
 * tall, 105 cells. The extents are symmetric about the core, but {@code fillSpace} still rotates
 * the box: EAST/WEST facings transpose the 5 x 7 base to 7 x 5 (dummyable2).</p>
 *
 * <p>The ports come from {@code TileEntityMachinePyroOven.getPorts()}: five cells two blocks along
 * {@code rot = dir.getRotation(DOWN)} (counter-clockwise in 1.20 terms, i.e.
 * {@link Direction#getCounterClockWise()}), spread two blocks either side along the facing axis,
 * plus the single smoke cell one block along {@code -rot} at {@code y + 2}. The original block's
 * rotated {@code getAllPorts} table names the same cells; only the order differs. The smoke cell is
 * the {@code Library.POS_Y} port of the tile.</p>
 */
final class PyroOvenLayout {
    /** {@code MachinePyroOven.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {2, 0, 3, 3, 2, 2};
    /** {@code getOffset()}. */
    static final int OFFSET = 3;
    /** Half-extent along X (west/east), as encoded in the part state. */
    static final int RADIUS_X = 2;
    /** Half-extent along Z (north/south), as encoded in the part state. */
    static final int RADIUS_Z = 3;
    /** {@code getDimensions()[0]}: the box is three blocks tall. */
    static final int HEIGHT = 2;
    /** 5 x 7 x 3. */
    static final int VOLUME = (RADIUS_X * 2 + 1) * (RADIUS_Z * 2 + 1) * (HEIGHT + 1);

    private PyroOvenLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits three blocks behind the clicked cell. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the rotated 5 x 7 x 3 box around the core, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        int[] rot = com.hbm.port.api.multiblock.MultiblockShape.rotate(DIMENSIONS, facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        for (int y = -rot[1]; y <= rot[0]; y++) {
            for (int x = -rot[4]; x <= rot[5]; x++) {
                for (int z = -rot[2]; z <= rot[3]; z++) {
                    BlockPos pos = core.offset(x, y, z);
                    if (!pos.equals(core)) result.add(pos);
                }
            }
        }
        return List.copyOf(result);
    }

    /** SOUTH-authored box (identity rotation); kept for the slice tests that build facing SOUTH. */
    static List<BlockPos> occupiedPositions(BlockPos core) {
        return occupiedPositions(core, Direction.SOUTH);
    }

    /** {@code TileEntityMachinePyroOven.getPorts()}, in declaration order. */
    static List<Port> ports(BlockPos core, Direction facing) {
        Direction rot = facing.getCounterClockWise();
        return List.of(
                new Port(core.relative(facing, 2).relative(rot, 2), rot),
                new Port(core.relative(facing, 1).relative(rot, 2), rot),
                new Port(core.relative(rot, 2), rot),
                new Port(core.relative(facing, -1).relative(rot, 2), rot),
                new Port(core.relative(facing, -2).relative(rot, 2), rot));
    }

    /** {@code getSmokePorts()}: {@code -rot} at {@code y + 2}, facing up. */
    static Port smokePort(BlockPos core, Direction facing) {
        Direction rot = facing.getCounterClockWise();
        return new Port(core.relative(rot, -1).relative(Direction.UP, 2), Direction.UP);
    }

    /** Port test on the core-relative cell, used for the part {@code PORT} flag. */
    static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return smokePort(core, facing).pos().equals(pos);
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor must be
     * replaceable. The anchor is skipped because the item is about to replace it.
     */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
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
