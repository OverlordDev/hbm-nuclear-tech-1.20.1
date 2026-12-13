package com.hbm.port.machine.utilmachines;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of one ported {@code BlockDummyable} multiblock.
 *
 * <p>The original {@code getDimensions()} array is {@code {up, down, north, south, west, east}}
 * and is filled by {@code MultiblockHandlerXR.fillSpace} as the box
 * {@code x - west .. x + east}, {@code y - down .. y + up}, {@code z - north .. z + south}. Multi-box
 * machines call {@code fillSpace} several times; the port stores the union of those boxes as
 * core-relative offsets, which is exactly the cell set the original occupies (the last fracking
 * tower box is redundant and therefore does not add cells).</p>
 *
 * <p>{@code offset} is the original {@code getOffset()}: the core sits {@code offset} blocks behind
 * the cell the item was used on, so an offset of 1 moves the core one block away from the player.
 * {@code radiusX}/{@code radiusZ}/{@code below} are the biases the invisible part block uses to
 * store its offset from the core.</p>
 */
public final class UtilMachineShape {
    private final int offset;
    private final int radiusX;
    private final int radiusZ;
    private final int below;
    private final int above;
    private final List<BlockPos> cells;
    private final Set<BlockPos> ports;

    public UtilMachineShape(int offset, int radiusX, int radiusZ, int below, int above,
            Collection<BlockPos> cells, Collection<BlockPos> ports) {
        this.offset = offset;
        this.radiusX = radiusX;
        this.radiusZ = radiusZ;
        this.below = below;
        this.above = above;
        Set<BlockPos> unique = new LinkedHashSet<>();
        for (BlockPos cell : cells) unique.add(cell.immutable());
        this.cells = List.copyOf(unique);
        this.ports = Set.copyOf(ports);
    }

    /** {@code BlockDummyable.getOffset()}. */
    public int offset() { return this.offset; }
    public int radiusX() { return this.radiusX; }
    public int radiusZ() { return this.radiusZ; }
    public int below() { return this.below; }
    public int above() { return this.above; }
    /** Core-relative cells, the core included, in the original fill order. */
    public List<BlockPos> cells() { return this.cells; }
    /** Core-relative cells that carry a port proxy ({@code makeExtra}). */
    public Set<BlockPos> ports() { return this.ports; }
    public int cellCount() { return this.cells.size(); }
    public int partCount() { return this.cells.size() - 1; }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core is {@code offset} blocks behind the click. */
    public BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), this.offset);
    }

    public List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(this.cells.size());
        for (BlockPos cell : this.cells) result.add(core.offset(cell));
        return result;
    }

    public boolean isPort(BlockPos relative) {
        return this.ports.contains(relative);
    }

    /** The part state offset from the core for {@link BlockPos} {@code cell}. */
    public int dx(BlockPos cell) { return cell.getX() + this.radiusX; }
    public int dy(BlockPos cell) { return cell.getY() + this.below; }
    public int dz(BlockPos cell) { return cell.getZ() + this.radiusZ; }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the anchor must be replaceable. */
    public boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos cell : this.cells) {
            BlockPos pos = core.offset(cell);
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    public static BlockPos[] box(int up, int down, int north, int south, int west, int east) {
        List<BlockPos> result = new ArrayList<>();
        for (int y = -down; y <= up; y++) {
            for (int x = -west; x <= east; x++) {
                for (int z = -north; z <= south; z++) result.add(new BlockPos(x, y, z));
            }
        }
        return result.toArray(new BlockPos[0]);
    }

    /** The same box with the original {@code MultiblockHandlerXR.rotate} applied first. */
    public static BlockPos[] rotatedBox(int up, int down, int north, int south, int west, int east, Direction dir) {
        int[] dim = new int[]{up, down, north, south, west, east};
        int[] rot;
        if (dir == Direction.NORTH) rot = new int[]{dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
        else if (dir == Direction.EAST) rot = new int[]{dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
        else if (dir == Direction.WEST) rot = new int[]{dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
        else rot = dim;
        return box(rot[0], rot[1], rot[2], rot[3], rot[4], rot[5]);
    }

    /** Adds the cells of {@code positions} shifted by {@code origin} to {@code target}. */
    public static void add(Collection<BlockPos> target, BlockPos origin, BlockPos[] positions) {
        for (BlockPos pos : positions) target.add(origin.offset(pos));
    }
}
