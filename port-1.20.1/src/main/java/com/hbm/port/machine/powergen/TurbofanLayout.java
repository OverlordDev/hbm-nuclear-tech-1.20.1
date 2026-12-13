package com.hbm.port.machine.powergen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineTurbofan}: {@code MultiblockHandlerXR}
 * dimensions {@code {2, 0, 1, 1, 3, 3}} with placement offset 1.
 *
 * <p>In the machine frame the west/east pair is the 7-block lateral axis of the jet engine and the
 * north/south pair is the 3-block depth axis, so the volume is 7 x 3 x 3 with the core in the
 * middle layer. The placed block becomes the front-middle cell, one block in front of the core,
 * exactly like {@code BlockDummyable.onBlockPlacedBy} with {@code o = -getOffset()}.</p>
 *
 * <p>The four {@code getAllPorts} cells are verbatim the original table entries
 * {@code {0,0,1,SOUTH}}, {@code {-1,0,1,SOUTH}}, {@code {0,0,-1,NORTH}} and
 * {@code {-1,0,-1,NORTH}}: the middle and the one-left cell of the front face and of the back
 * face. Those are the four cells {@code MachineTurbofan.fillSpace} upgraded with {@code makeExtra}
 * ({@code TileEntityProxyCombo().fluid().power()}) and the four cells
 * {@code TileEntityMachineTurbofan.getConPos()} reads for its redstone gate.</p>
 */
public final class TurbofanLayout {
    /** {@code getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {2, 0, 1, 1, 3, 3};
    /** {@code dimensions[0]}: two layers above the core. */
    public static final int HEIGHT = 2;
    /** {@code dimensions[2]}: one layer behind the core. */
    public static final int BEHIND = 1;
    /** {@code dimensions[3]}: one layer in front of the core. */
    public static final int FRONT = 1;
    /** {@code dimensions[4]} and {@code dimensions[5]}: three cells to either side. */
    public static final int LATERAL = 3;
    /** {@code getOffset()}: the placed block becomes the front-middle cell. */
    public static final int OFFSET = 1;
    /** 7 x 3 x 3 cells, core included. */
    public static final int VOLUME = (LATERAL * 2 + 1) * (BEHIND + FRONT + 1) * (HEIGHT + 1);
    /** Largest horizontal offset of any cell from the core, used to bias the part state. */
    public static final int BIAS = 3;

    private TurbofanLayout() { }

    /** {@code ForgeDirection.getRotation(UP)} on the machine facing; NORTH becomes EAST. */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = clicked anchor - offset * facing. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 7 x 3 x 3 volume, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int depth = -BEHIND; depth <= FRONT; depth++) {
                for (int lat = -LATERAL; lat <= LATERAL; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * {@code TileEntityMachineTurbofan.getPorts()}: middle and left cell of the front face, then
     * middle and left cell of the back face. "Left" is the counter-clockwise lateral cell, which is
     * what {@code -rot} is in the original with {@code rot = facing}.
     */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(facing), facing),
                new Port(core.relative(facing).relative(lateral.getOpposite()), facing),
                new Port(core.relative(facing.getOpposite()), facing.getOpposite()),
                new Port(core.relative(facing.getOpposite()).relative(lateral.getOpposite()), facing.getOpposite()));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the placed block must be replaceable. */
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
