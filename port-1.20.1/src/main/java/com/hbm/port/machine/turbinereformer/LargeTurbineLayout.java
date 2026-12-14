package com.hbm.port.machine.turbinereformer;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineLargeTurbine}.
 *
 * <p>{@code getDimensions()} is {@code {1, 0, 3, 1, 1, 1}} with placement offset 1: the core sits
 * one block behind the clicked anchor, the machine is five blocks long along the facing axis
 * (three behind the core, one in front), three blocks wide and two blocks high, 30 cells in
 * total. {@code MultiblockHandlerXR.rotate} only transposes the horizontal extents for the
 * east/west facings, so the volume stays 30 for every direction.</p>
 *
 * <p>The ports are exactly {@code TileEntityMachineLargeTurbine.getPorts()}: the front cell plus
 * the two lateral cells of the core layer, all three carrying the core's own horizontal direction.
 * The block also upgrades the far rear cell and those same three cells through
 * {@code makeExtra} ({@link #blockConnectors}); the tile never created a network node on the rear
 * cell, so only the three {@link #ports} cells get a block entity here.</p>
 */
public final class LargeTurbineLayout {
    /** {@code MachineLargeTurbine.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {1, 0, 3, 1, 1, 1};
    /** {@code getOffset()}: the anchor is one block in front of the core. */
    public static final int OFFSET = 1;
    /** {@code dimensions[2]}: three blocks behind the core. */
    public static final int DEPTH_BACK = 3;
    /** {@code dimensions[3]}: one block in front of the core (the clicked anchor). */
    public static final int DEPTH_FRONT = 1;
    /** {@code dimensions[4]} and {@code dimensions[5]}. */
    public static final int LATERAL_RADIUS = 1;
    /** {@code dimensions[0]}; down is 0. */
    public static final int HEIGHT = 1;
    /** {@code (3 + 1 + 1) * (1 + 1 + 1) * (1 + 0 + 1)}. */
    public static final int VOLUME = 30;

    private LargeTurbineLayout() { }

    /** {@code getDimensions()} in the original order: up, down, north, south, west, east. */
    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    /** {@code getOffset()}. */
    public static int offset() {
        return OFFSET;
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = clicked anchor - offset * facing. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** {@code ForgeDirection.getRotation(UP)} is clockwise in 1.20.1. */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** Every cell of the 5 x 3 x 2 volume, with the facing axis as the five-block axis. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int depth = -DEPTH_BACK; depth <= DEPTH_FRONT; depth++) {
                for (int lat = -LATERAL_RADIUS; lat <= LATERAL_RADIUS; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code TileEntityMachineLargeTurbine.getPorts()}: front cell and both lateral cells. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(lateral), lateral),
                new Port(core.relative(lateral.getOpposite()), lateral.getOpposite()),
                new Port(core.relative(facing), facing)
        );
    }

    /** {@code MachineLargeTurbine.onBlockPlacedBy}: the four {@code makeExtra} cells. */
    public static List<Port> blockConnectors(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(facing.getOpposite(), DEPTH_BACK), facing.getOpposite()),
                new Port(core.relative(facing), facing),
                new Port(core.relative(lateral), lateral),
                new Port(core.relative(lateral.getOpposite()), lateral.getOpposite())
        );
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked
     * anchor must be replaceable. The anchor is skipped because the item is about to replace it.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (!isFree(level, pos, anchor)) return false;
        }
        return true;
    }

    /** Shared replaceability test; the cell about to be replaced by the item counts as free. */
    private static boolean isFree(Level level, BlockPos pos, BlockPos anchor) {
        if (pos.equals(anchor)) return true;
        if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        return level.getBlockState(pos).canBeReplaced();
    }

    /** Port position plus the direction pointing away from the core. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
