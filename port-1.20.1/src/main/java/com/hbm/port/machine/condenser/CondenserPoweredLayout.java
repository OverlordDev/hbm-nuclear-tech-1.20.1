package com.hbm.port.machine.condenser;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineCondenserPowered}:
 * {@code MultiblockHandlerXR} dimensions {2, 0, 1, 1, 3, 3} with placement offset 1.
 *
 * <p>The dimensions are up 2, down 0, north 1, south 1, west 3 and east 3, so the filled volume
 * is 3 blocks along the facing axis, 7 blocks across and 3 blocks high. The core sits in the
 * middle of the footprint on the bottom layer and the clicked block becomes the front-middle
 * block, one block in front of the core, exactly like {@code BlockDummyable.onBlockPlacedBy} with
 * {@code o = -getOffset()}.</p>
 *
 * <p>{@code MachineCondenserPowered.getAllPorts(ForgeDirection)} rotates an anchor-relative table
 * and {@code TileEntityCondenserPowered.getPorts()} uses {@code TilePortShapes.condenser}; both
 * produce the same six core-relative cells exposed by {@link #ports}, at height 1: the two outer
 * cells of the lateral middle row and the four inner cells of the front and rear faces. All six
 * carry a {@code TileEntityProxyCombo().power().fluid()}, so every port accepts both networks.</p>
 */
public final class CondenserPoweredLayout {
    /** {@code dimensions[0]} (up); down is 0. */
    public static final int HEIGHT = 2;
    /** {@code dimensions[2]} (north) and {@code dimensions[3]} (south). */
    public static final int DEPTH = 1;
    /** {@code dimensions[4]} (west) and {@code dimensions[5]} (east). */
    public static final int LATERAL_RADIUS = 3;
    /** Every cell of the 7 x 3 x 3 volume. */
    public static final int VOLUME = (DEPTH * 2 + 1) * (LATERAL_RADIUS * 2 + 1) * (HEIGHT + 1);
    /** {@code getOffset()}: the anchor is this many blocks in front of the core. */
    public static final int OFFSET = 1;

    private CondenserPoweredLayout() { }

    /** {@code getDimensions()} in the original order: up, down, north, south, west, east. */
    public static int[] dimensions() {
        return new int[] {HEIGHT, 0, DEPTH, DEPTH, LATERAL_RADIUS, LATERAL_RADIUS};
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

    /**
     * {@code ForgeDirection.getOrientation(meta - 10).getRotation(UP)}: in 1.7.10 NORTH rotates to
     * EAST, which is {@link Direction#getClockWise()} in 1.20.1.
     */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** Every cell of the volume, with the facing axis as the 3-block axis. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int depth = -DEPTH; depth <= DEPTH; depth++) {
                for (int lat = -LATERAL_RADIUS; lat <= LATERAL_RADIUS; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code getAllPorts(dir)} and {@code TilePortShapes.condenser}, core-relative. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(lateral, LATERAL_RADIUS).above(1), lateral),
                new Port(core.relative(lateral, -LATERAL_RADIUS).above(1), lateral.getOpposite()),
                new Port(core.relative(facing, 1).relative(lateral).above(1), facing),
                new Port(core.relative(facing, 1).relative(lateral.getOpposite()).above(1), facing),
                new Port(core.relative(facing, -1).relative(lateral).above(1), facing.getOpposite()),
                new Port(core.relative(facing, -1).relative(lateral.getOpposite()).above(1), facing.getOpposite())
        );
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked
     * anchor must be replaceable. The anchor is skipped because the item is about to replace it;
     * the core is checked and must be free.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Port position plus the direction pointing away from the core. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
