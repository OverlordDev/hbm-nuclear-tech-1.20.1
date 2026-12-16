package com.hbm.port.api.multiblock;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Faithful port of the original {@code BlockDummyable} placement geometry: one
 * {@code getDimensions()} array {@code {up, down, north, south, west, east}}, a
 * {@code getOffset()} (core sits that many blocks behind the clicked anchor, opposite the
 * placement facing) and an optional {@code getHeightOffset()}. Rotation and cell filling follow
 * {@code MultiblockHandlerXR.rotate}/{@code fillSpace} exactly, including the dummy-metadata
 * priority (below, above, west, east, north, south) and the 2000-cell safety cap.
 *
 * <p>Multi-box machines (fracking tower, chungus) whose sub-boxes use fixed directions keep their
 * slice-local shape classes; this class covers the single-box majority and the generic layer.
 */
public final class MultiblockShape {
    /** One footprint cell relative to the core. {@code meta} is the original dummy metadata direction. */
    public record Cell(BlockPos relative, Direction meta, boolean core) { }

    private final int[] dimensions;
    private final int offset;
    private final int heightOffset;

    public MultiblockShape(int[] dimensions, int offset) {
        this(dimensions, offset, 0);
    }

    public MultiblockShape(int[] dimensions, int offset, int heightOffset) {
        if (dimensions == null || dimensions.length != 6) {
            throw new IllegalArgumentException("dimensions must be {up, down, north, south, west, east}");
        }
        this.dimensions = dimensions.clone();
        this.offset = offset;
        this.heightOffset = heightOffset;
    }

    public int[] dimensions() { return this.dimensions.clone(); }
    /** Original {@code getOffset()}. */
    public int offset() { return this.offset; }
    /** Original {@code getHeightOffset()}. */
    public int heightOffset() { return this.heightOffset; }

    /** {@code MultiblockHandlerXR.rotate}: SOUTH is identity, UP/DOWN keep the box. */
    public static int[] rotate(int[] dim, Direction dir) {
        if (dir == Direction.SOUTH || dir == Direction.UP || dir == Direction.DOWN) return dim.clone();
        if (dir == Direction.NORTH) return new int[]{dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
        if (dir == Direction.EAST) return new int[]{dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
        return new int[]{dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = anchor - facing * offset, plus height offset. */
    public BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), this.offset).above(this.heightOffset);
    }

    /** {@code BlockDummyable.onBlockPlacedBy} facing from player yaw: floor(yaw * 4 / 360 + 0.5) &amp; 3 mapped 0=&gt;NORTH, 1=&gt;EAST, 2=&gt;SOUTH, 3=&gt;WEST. */
    public static Direction placementFacing(float yaw) {
        int i = (int) Math.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
        return switch (i) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            default -> Direction.WEST;
        };
    }

    /**
     * Footprint cells in the original {@code fillSpace} loop order (x outer, then y, then z),
     * core included. Each dummy's {@code meta} is the fillSpace direction from the core to the
     * cell; {@code findCore} in the original stepped opposite to it.
     */
    public List<Cell> cells(Direction facing) {
        int[] rot = rotate(this.dimensions, facing);
        List<Cell> result = new ArrayList<>();
        boolean capped = false;
        for (int x = -rot[4]; x <= rot[5] && !capped; x++) {
            for (int y = -rot[1]; y <= rot[0] && !capped; y++) {
                for (int z = -rot[2]; z <= rot[3]; z++) {
                    Direction meta;
                    if (y < 0) meta = Direction.DOWN;
                    else if (y > 0) meta = Direction.UP;
                    else if (x < 0) meta = Direction.WEST;
                    else if (x > 0) meta = Direction.EAST;
                    else if (z < 0) meta = Direction.NORTH;
                    else if (z > 0) meta = Direction.SOUTH;
                    else {
                        result.add(new Cell(new BlockPos(x, y, z), null, true));
                        continue;
                    }
                    result.add(new Cell(new BlockPos(x, y, z), meta, false));
                    if (result.size() > 2000) { capped = true; break; }
                }
            }
        }
        return result;
    }

    /** World positions of every footprint cell for a core at {@code core}. */
    public List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>();
        for (Cell cell : cells(facing)) result.add(core.offset(cell.relative()));
        return result;
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the anchor must be replaceable and inside the world. */
    public boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        int count = 0;
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
            if (++count > 2000) return false;
        }
        return true;
    }

    /**
     * Faithful port of {@code BlockDummyable.rotatePorts}: ports are authored facing SOUTH
     * ({@code {x, y, z, faceOrdinal}}), rotated by the placement facing, then shifted by
     * {@code -facing * getOffset()} so they end up core-relative.
     */
    public int[][] rotatePorts(int[][] ports, Direction facing) {
        Direction rot = facing.getClockWise();
        int[][] result = new int[ports.length][4];
        for (int i = 0; i < ports.length; i++) {
            int nx = ports[i][0];
            int ny = ports[i][1];
            int nz = ports[i][2];
            Direction face = Direction.values()[ports[i][3]];
            result[i][0] = nx * rot.getStepX() + nz * facing.getStepX();
            result[i][1] = ny;
            result[i][2] = nx * rot.getStepZ() + nz * facing.getStepZ();
            int fx = face.getStepX() * rot.getStepX() + face.getStepZ() * facing.getStepX();
            int fz = face.getStepX() * rot.getStepZ() + face.getStepZ() * facing.getStepZ();
            int fy = face.getStepY();
            for (Direction dir : Direction.values()) {
                if (dir.getStepX() == fx && dir.getStepY() == fy && dir.getStepZ() == fz) {
                    result[i][3] = dir.ordinal();
                    break;
                }
            }
            result[i][0] += facing.getStepX() * -this.offset;
            result[i][2] += facing.getStepZ() * -this.offset;
        }
        return result;
    }
}
