package com.hbm.port.block.legacy3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the four dummyable machines of this slice, transcribed from the
 * original {@code getDimensions()}/{@code getOffset()}/{@code getAllPorts()} tables and
 * {@code MultiblockHandlerXR.rotate}.
 */
public final class Legacy3Layout {
    public enum Kind {
        /** {@code MachineLPW2}: {6,0,3,3,9,10}, offset 3, no ports. */
        LPW2(new int[][]{{6, 0, 3, 3, 9, 10}}, 3, false, new int[0][]),
        /** {@code MachineChungus}: main + three extensions + the extra frontier cell, offset 3. */
        CHUNGUS(new int[][]{{3, 0, 0, 3, 2, 2}, {4, -4, 0, 3, 1, 1}, {3, 0, 6, -1, 1, 1}, {2, 0, 10, -7, 1, 1}},
                3, true, new int[][]{{0, 2, 4}, {0, 0, -10}, {2, 0, 0}, {-2, 0, 0}}),
        /** {@code MachineSatLink}: {6,0,1,0,1,0}, offset 0, eight port entries -> four base cells. */
        SATLINK(new int[][]{{6, 0, 1, 0, 1, 0}}, 0, false,
                new int[][]{{1, 0, 0}, {1, 0, -1}, {0, 0, 0}, {0, 0, -1}}),
        /** {@code MachineTrackingRadar}: {9,0,1,1,1,1}, offset 1, eight port entries -> four corners. */
        RADAR(new int[][]{{9, 0, 1, 1, 1, 1}}, 1, false,
                new int[][]{{1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1}});

        public final int[][] dimensions;
        public final int offset;
        public final boolean extraFrontCell;
        public final int[][] portOffsets;

        Kind(int[][] dimensions, int offset, boolean extraFrontCell, int[][] portOffsets) {
            this.dimensions = dimensions;
            this.offset = offset;
            this.extraFrontCell = extraFrontCell;
            this.portOffsets = portOffsets;
        }
    }

    private Legacy3Layout() { }

    /** {@code MultiblockHandlerXR.rotate}: U, D, N, S, W, E when facing south. */
    public static int[] rotate(int[] dim, Direction facing) {
        if (facing == Direction.SOUTH) return dim.clone();
        if (facing == Direction.NORTH) return new int[]{dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
        if (facing == Direction.EAST) return new int[]{dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
        if (facing == Direction.WEST) return new int[]{dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
        throw new IllegalArgumentException("Horizontal facing required: " + facing);
    }

    /** Every cell of the machine footprint, core included. */
    public static List<BlockPos> positions(Kind kind, BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        for (int[] dim : kind.dimensions) {
            int[] rot = rotate(dim, facing);
            for (int x = -rot[4]; x <= rot[5]; x++) {
                for (int y = -rot[1]; y <= rot[0]; y++) {
                    for (int z = -rot[2]; z <= rot[3]; z++) result.add(core.offset(x, y, z));
                }
            }
        }
        if (kind.extraFrontCell) result.add(core.relative(facing, 4).above(2));
        return List.copyOf(result);
    }

    public static BlockPos anchor(Kind kind, BlockPos core, Direction facing) {
        return core.relative(facing, kind.offset);
    }

    public static BlockPos coreFromAnchor(Kind kind, BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), kind.offset);
    }

    private static BlockPos rotateOffset(int nx, int ny, int nz, Direction facing) {
        Direction rot = facing.getClockWise();
        return new BlockPos(nx * rot.getStepX() + nz * facing.getStepX(), ny,
                nx * rot.getStepZ() + nz * facing.getStepZ());
    }

    /** Unique cells of the original {@code getAllPorts}, core-relative. */
    public static Set<BlockPos> portOffsets(Kind kind, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        for (int[] port : kind.portOffsets) result.add(rotateOffset(port[0], port[1], port[2], facing));
        return result;
    }

    public static boolean isPort(Kind kind, BlockPos core, Direction facing, BlockPos pos) {
        return portOffsets(kind, facing).contains(pos.offset(-core.getX(), -core.getY(), -core.getZ()));
    }

    /** {@code MultiblockHandlerXR.checkSpace} plus the extra frontier cell of the chungus. */
    public static boolean canPlace(Level level, Kind kind, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : positions(kind, core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
                return false;
            }
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Core-relative cells of all six neighbours of every {@code cm_flux}/{@code cm_heat} component. */
    public static List<BlockPos> componentNeighbours(BlockPos pos) {
        List<BlockPos> list = new ArrayList<>(6);
        for (Direction dir : Direction.values()) list.add(pos.relative(dir));
        return list;
    }
}
