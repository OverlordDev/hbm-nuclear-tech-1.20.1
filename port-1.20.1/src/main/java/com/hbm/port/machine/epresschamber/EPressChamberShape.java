package com.hbm.port.machine.epresschamber;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of one ported {@code BlockDummyable} of this slice.
 *
 * <p>The original {@code getDimensions()} array is {@code {up, down, north, south, west, east}} and
 * is filled by {@code MultiblockHandlerXR.fillSpace} as the box {@code x - west .. x + east},
 * {@code y - down .. y + up}, {@code z - north .. z + south}. Multi-box machines call
 * {@code fillSpace} several times; the port stores the union of those boxes as core-relative
 * offsets, which is exactly the cell set the original occupies.</p>
 *
 * <p>Cells are written in the frame of the original {@code getDimensions()} tables, i.e. the frame
 * that {@code MultiblockHandlerXR.rotate} leaves untouched for {@code ForgeDirection.SOUTH}. Local
 * {@code +X} is the placement facing and local {@code +Z} is {@code facing.getClockWise()}, so
 * {@link #rotate(BlockPos, Direction)} is a plain 90 degree rotation and no mirroring is
 * involved.</p>
 *
 * <p>{@code offset} is the original {@code getOffset()}: the core sits {@code offset} blocks behind
 * the cell the item was used on. {@code radiusX}/{@code radiusZ}/{@code below} are the biases the
 * invisible part block uses to store its offset from the core.</p>
 */
public final class EPressChamberShape {
    private final int offset;
    private final int radiusX;
    private final int radiusZ;
    private final int below;
    private final int above;
    private final List<BlockPos> cells;

    public EPressChamberShape(int offset, int radiusX, int radiusZ, int below, int above,
            Collection<BlockPos> cells) {
        this.offset = offset;
        this.radiusX = radiusX;
        this.radiusZ = radiusZ;
        this.below = below;
        this.above = above;
        Set<BlockPos> unique = new LinkedHashSet<>();
        for (BlockPos cell : cells) unique.add(cell.immutable());
        this.cells = List.copyOf(unique);
    }

    /** {@code BlockDummyable.getOffset()}. */
    public int offset() { return this.offset; }
    public int radiusX() { return this.radiusX; }
    public int radiusZ() { return this.radiusZ; }
    public int below() { return this.below; }
    public int above() { return this.above; }
    /** Core-relative cells in the south frame, the core included, in the original fill order. */
    public List<BlockPos> cells() { return this.cells; }
    public int cellCount() { return this.cells.size(); }
    public int partCount() { return this.cells.size() - 1; }

    /** The same cells rotated into the placement facing, the core included. */
    public List<BlockPos> cells(Direction facing) {
        List<BlockPos> result = new ArrayList<>(this.cells.size());
        for (BlockPos cell : this.cells) result.add(rotate(cell, facing));
        return result;
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core is {@code offset} blocks behind the click. */
    public BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), this.offset);
    }

    /** The part state offset from the core for {@link BlockPos} {@code cell} in the south frame. */
    public int dx(BlockPos cell) { return cell.getX() + this.radiusX; }
    public int dy(BlockPos cell) { return cell.getY() + this.below; }
    public int dz(BlockPos cell) { return cell.getZ() + this.radiusZ; }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the anchor must be replaceable. */
    public boolean canPlace(Level level, BlockPos core, Direction facing, BlockPos anchor) {
        for (BlockPos cell : this.cells(facing)) {
            BlockPos pos = core.offset(cell);
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** One {@code MultiblockHandlerXR.fillSpace} box, south frame. */
    public static BlockPos[] box(int up, int down, int north, int south, int west, int east) {
        List<BlockPos> result = new ArrayList<>();
        for (int y = -down; y <= up; y++) {
            for (int x = -west; x <= east; x++) {
                for (int z = -north; z <= south; z++) result.add(new BlockPos(x, y, z));
            }
        }
        return result.toArray(new BlockPos[0]);
    }

    /** Adds the cells of {@code positions} shifted by {@code origin} to {@code target}. */
    public static void add(Collection<BlockPos> target, BlockPos origin, BlockPos[] positions) {
        for (BlockPos pos : positions) target.add(origin.offset(pos));
    }

    /** Rotates a south-frame cell so local {@code +X} follows {@code facing}. */
    public static BlockPos rotate(BlockPos cell, Direction facing) {
        int x = cell.getX();
        int y = cell.getY();
        int z = cell.getZ();
        return switch (facing) {
            case NORTH -> new BlockPos(z, y, -x);
            case EAST -> new BlockPos(x, y, z);
            case SOUTH -> new BlockPos(-z, y, x);
            case WEST -> new BlockPos(-x, y, -z);
            default -> cell;
        };
    }
}
