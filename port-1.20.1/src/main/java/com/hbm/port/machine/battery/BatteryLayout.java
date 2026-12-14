package com.hbm.port.machine.battery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the three {@code BlockDummyable} battery machines, using the original
 * {@code MultiblockHandlerXR} dimensions and placement offsets:
 *
 * <ul>
 *   <li>battery socket: {@code {1, 0, 1, 0, 1, 0}}, offset 0 - a 2 x 2 x 2 volume with the core at
 *       the front-bottom corner;</li>
 *   <li>FEnSU ({@code machine_battery_redd}): {@code {9, 0, 2, 2, 4, 4}}, offset 2 - a 9 x 5 x 10
 *       volume, long axis perpendicular to the facing;</li>
 *   <li>BAT9000 ({@code machine_bat9000}): {@code {4, 0, 2, 2, 1, 1}}, offset 2 - a 3 x 5 x 5
 *       centre plus the two 3 x 3 x 5 wings of the original's two extra fill passes.</li>
 * </ul>
 *
 * <p>Cells are defined in the original's "looking north" reference frame (facing south) and then
 * rotated with the facing; the transform is the same one {@code MultiblockHandlerXR.rotate}
 * applies, so a given machine occupies the same world cells as in 1.7.10.</p>
 */
public final class BatteryLayout {
    public enum Kind {
        SOCKET(8, 0),
        REDD(450, 2),
        TANK(165, 2);

        public final int volume;
        public final int offset;

        Kind(int volume, int offset) {
            this.volume = volume;
            this.offset = offset;
        }
    }

    private BatteryLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: {@code core = anchor - facing * offset}. */
    public static BlockPos coreFromAnchor(Kind kind, BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), kind.offset);
    }

    /** Every cell of the machine, core included, in world coordinates. */
    public static List<BlockPos> cells(Kind kind, BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(kind.volume);
        switch (kind) {
            case SOCKET -> {
                for (int y = 0; y <= 1; y++) for (int x = -1; x <= 0; x++) for (int z = -1; z <= 0; z++) {
                    result.add(cell(core, facing, x, y, z));
                }
            }
            case REDD -> {
                for (int y = 0; y <= 9; y++) for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) {
                    result.add(cell(core, facing, x, y, z));
                }
            }
            case TANK -> {
                for (int y = 0; y <= 4; y++) {
                    for (int x = -1; x <= 1; x++) for (int z = -2; z <= 2; z++) result.add(cell(core, facing, x, y, z));
                    for (int side : new int[]{-1, 1}) for (int i = 0; i < 3; i++) {
                        int x = side * (2 + i);
                        for (int z = -1; z <= 1; z++) result.add(cell(core, facing, x, y, z));
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * The original port cells. The socket and the FEnSU rotate their {@code getAllPorts} tables;
     * the BAT9000 adds its eight port cells with plain world offsets in {@code fillSpace}, so those
     * are not rotated (original behaviour kept).
     */
    public static List<BlockPos> ports(Kind kind, BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>();
        switch (kind) {
            case SOCKET -> {
                for (int x = -1; x <= 0; x++) for (int z = -1; z <= 0; z++) result.add(cell(core, facing, x, 0, z));
            }
            case REDD -> {
                for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2}) result.add(cell(core, facing, x, 0, z));
                for (int x : new int[]{-4, 4}) result.add(cell(core, facing, x, 0, 0));
            }
            case TANK -> {
                for (int[] port : new int[][]{{1, 2}, {-1, 2}, {1, -2}, {-1, -2}, {2, 1}, {-2, 1}, {2, -1}, {-2, -1}}) {
                    result.add(core.offset(port[0], 0, port[1]));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * {@code MultiblockHandlerXR.checkSpace}: every cell except the just-placed anchor must be
     * replaceable, and the whole volume must be inside the world border and loaded height.
     */
    public static boolean canPlace(Level level, Kind kind, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : cells(kind, core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** The {@code MultiblockHandlerXR.rotate} yaw transform, base frame facing south. */
    public static BlockPos cell(BlockPos core, Direction facing, int x, int y, int z) {
        return switch (facing) {
            case EAST -> core.offset(z, y, -x);
            case NORTH -> core.offset(-x, y, -z);
            case WEST -> core.offset(-z, y, x);
            default -> core.offset(x, y, z);
        };
    }
}
