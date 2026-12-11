package com.hbm.port.machine.boiler;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineHeatBoiler}:
 * {@code MultiblockHandlerXR} dimensions {3, 0, 1, 1, 1, 1} with placement offset 1.
 *
 * <p>That is a 3 x 4 x 3 volume with the core on the bottom layer. The footprint is symmetric
 * (one block forward, backward, left and right of the core), so the set of occupied positions is
 * the same for every horizontal facing; only the front anchor and the three fluid ports rotate.
 * The block the item is used on becomes the front-middle part of the bottom layer, one block in
 * front of the core, exactly like {@code BlockDummyable.onBlockPlacedBy}.</p>
 *
 * <p>The three original {@code getPorts()} positions are the two lateral middle blocks of the
 * bottom layer and the centre of the top layer. Their outward direction is the lateral direction
 * (i.e. the facing rotated 90 degrees around UP, matching
 * {@code ForgeDirection.getRotation(UP)}) and {@code UP} for the top port.</p>
 */
public final class HeatBoilerLayout {
    public static final int RADIUS = 1;
    public static final int HEIGHT = 3;
    public static final int VOLUME = 3 * 4 * 3;

    private HeatBoilerLayout() { }

    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 4 x 3 volume; rotation-invariant because the footprint is square. */
    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) result.add(core.offset(x, y, z));
            }
        }
        return List.copyOf(result);
    }

    /** {@code TileEntityHeatBoiler.getPorts()}: front-lateral, back-lateral and top-centre. */
    public static List<BlockPos> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(core.relative(lateral), core.relative(lateral.getOpposite()), core.above(HEIGHT));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        Direction lateral = lateral(facing);
        return pos.equals(core.relative(lateral)) || pos.equals(core.relative(lateral.getOpposite()))
                || pos.equals(core.above(HEIGHT));
    }

    /**
     * {@code ForgeDirection.getOrientation(meta - offset).getRotation(ForgeDirection.UP)}: in
     * 1.7.10 NORTH rotates to EAST, which is {@link Direction#getClockWise()} in 1.20.1.
     */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked
     * anchor must be replaceable. The core is checked, the anchor is skipped because the item is
     * about to replace it.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
