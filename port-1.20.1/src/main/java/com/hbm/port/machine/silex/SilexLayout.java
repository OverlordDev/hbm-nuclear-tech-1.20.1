package com.hbm.port.machine.silex;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineSILEX}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 1, 1, 1, 1}} with placement offset 1: the core sits
 * on the bottom layer in the centre of a 3 x 3 x 3 volume, one block behind the clicked anchor.
 * Every other cell is an invisible dummy; the original {@code createNewTileEntity} returns the
 * SILEX for metadata 12..15 and a {@code TileEntityProxyCombo(true, false, true)} for every
 * 6..11, i.e. every dummy carries a fluid proxy.</p>
 *
 * <p>{@code getAllPorts(dir)} is the two lateral middle cells; the core's {@code getPorts()} uses
 * {@code getRotation(UP)} of the facing, which is the 1.20 {@link Direction#getClockWise()} axis
 * pair. Both port cells connect outwards along their own lateral direction only.</p>
 */
public final class SilexLayout {
    /** {@code getDimensions()}: up, down, forward, backward, left, right. */
    public static final int[] DIMENSIONS = {2, 0, 1, 1, 1, 1};
    /** {@code getOffset()}. */
    public static final int OFFSET = 1;
    /** {@code getDimensions()[0]}. */
    public static final int HEIGHT = 2;
    /** 3 x 3 x 3 cells. */
    public static final int VOLUME = 27;

    private SilexLayout() { }

    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    public static int offset() {
        return OFFSET;
    }

    /** {@code ForgeDirection.getOrientation(meta - 10).getRotation(UP)}; NORTH -> EAST in both. */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = clicked anchor - offset * facing. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the multiblock, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int depth = -1; depth <= 1; depth++) {
                for (int side = -1; side <= 1; side++) {
                    result.add(core.relative(facing, depth).relative(lateral, side).above(y));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code TileEntitySILEX.getPorts()}: the two lateral middle cells, facing outwards. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(lateral).above(1), lateral),
                new Port(core.relative(lateral, -1).above(1), lateral.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every occupied cell except the anchor must be free. */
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
