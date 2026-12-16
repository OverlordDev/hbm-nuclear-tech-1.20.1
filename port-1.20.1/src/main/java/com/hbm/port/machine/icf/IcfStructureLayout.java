package com.hbm.port.machine.icf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Placement geometry of {@code MachineICF} and {@code BlockICFStruct}, the 17 block long ICF
 * reactor vessel.
 *
 * <p>The original {@code BlockDummyable} dimensions are {5, 0, 1, 1, 8, 8}: five blocks above the
 * core, none below, one cell forward, one backward and eight to each side. The two
 * {@code getAllDimensions} extras are the upper wings, {1, 1, -1, 2, 8, 8} and {1, 1, 2, -1, 8, 8},
 * shifted three blocks up by {@code fillSpace}: one 17 x 3 x 2 slab on each side of the core plane.
 * The union is 17 x 6 x 3 plus the two wing rows, 408 cells:</p>
 *
 * <ul>
 *   <li>y 0..1: depth -1..1;</li>
 *   <li>y 2..4: depth -2..2;</li>
 *   <li>y 5: depth -1..1.</li>
 * </ul>
 *
 * <p>The five {@code getAllPorts} cells are the top centre (0, 5, 0) and the four lateral cells
 * (+/-6, 3, +/-2). Every other cell is a plain dummy. The core sits on the bottom centre cell; the
 * original placement offset is 1, so a directly placed core block moves one cell backwards.</p>
 *
 * <p>The structure block scan of {@code TileEntityICFStruct} uses the component variants 0, 2 and
 * 4 only: variant 0 floor, variant 2 on the inner five rows and the centre spine, variant 4 on the
 * outer rows. Variants 1 and 3 are the welded/riveted intermediates of the original blowtorch and
 * boltgun upgrades.</p>
 */
public final class IcfStructureLayout {
    /** {@code getDimensions()}: up, down, forward, backward, left, right. */
    public static final int[] DIMENSIONS = {5, 0, 1, 1, 8, 8};
    /** The two {@code getAllDimensions()} extras, in the original orientation. */
    public static final int[][] EXTRA_DIMENSIONS = {
            {1, 1, -1, 2, 8, 8, 0, 3, 0},
            {1, 1, 2, -1, 8, 8, 0, 3, 0}
    };
    /** {@code getOffset()}. */
    public static final int OFFSET = 1;
    /** Eight cells to each side, so a 17 block wide vessel. */
    public static final int HALF_WIDTH = 8;
    /** Five blocks above the core. */
    public static final int HEIGHT = 5;
    /** The unique body cell count: 17 * (6 + 9 + 9). */
    public static final int CELL_COUNT = 408;
    /** Top centre plus the four side ports. */
    public static final int PORT_COUNT = 5;

    private static final List<Cell> CELLS = buildCells();
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private IcfStructureLayout() { }

    /** One local body cell: lateral dx, height y, forward dz and whether it is a port. */
    public record Cell(int dx, int y, int dz, boolean port) {
    }

    /** The 408 local cells in the original fill order (y, lateral, depth). */
    public static List<Cell> cells() {
        return CELLS;
    }

    /** {@code getDimensions()}. */
    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    /** {@code getAllDimensions()}. */
    public static int[][] allDimensions() {
        int[][] copy = new int[EXTRA_DIMENSIONS.length + 1][];
        copy[0] = dimensions();
        for (int i = 0; i < EXTRA_DIMENSIONS.length; i++) copy[i + 1] = EXTRA_DIMENSIONS[i].clone();
        return copy;
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = anchor - facing * 1. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** {@code ForgeDirection.getRotation(UP)}: NORTH rotates to EAST, i.e. clockwise in 1.20. */
    public static Direction lateral(Direction facing) {
        return facing.getClockWise();
    }

    /** Whether the local cell belongs to the 408 block body. */
    public static boolean isBodyCell(int dx, int y, int dz) {
        if (Math.abs(dx) > HALF_WIDTH || y < 0 || y > HEIGHT) return false;
        if (y >= 2 && y <= 4) return Math.abs(dz) <= 2;
        return Math.abs(dz) <= 1;
    }

    /** {@code getAllPorts}: the top centre and the four lateral cells. */
    public static boolean isPort(int dx, int y, int dz) {
        if (dx == 0 && y == HEIGHT && dz == 0) return true;
        return y == 3 && Math.abs(dx) == 6 && Math.abs(dz) == 2;
    }

    /** The component variant of the original structure scan for a body cell. */
    public static int componentVariant(int dx, int y, int dz) {
        if (y == 0) return 0;
        if (y == 3 && dz == 0) return 2;
        return Math.abs(dx) <= 2 ? 2 : 4;
    }

    private static List<Cell> buildCells() {
        List<Cell> cells = new ArrayList<>(CELL_COUNT);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int dx = -HALF_WIDTH; dx <= HALF_WIDTH; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (isBodyCell(dx, y, dz)) cells.add(new Cell(dx, y, dz, isPort(dx, y, dz)));
                }
            }
        }
        if (cells.size() != CELL_COUNT) throw new IllegalStateException("ICF layout has " + cells.size() + " cells");
        return List.copyOf(cells);
    }

    /** The world position of a local cell. */
    public static BlockPos position(BlockPos core, Direction facing, Cell cell) {
        Direction lateral = lateral(facing);
        int x = core.getX() + lateral.getStepX() * cell.dx() + facing.getStepX() * cell.dz();
        int y = core.getY() + cell.y();
        int z = core.getZ() + lateral.getStepZ() * cell.dx() + facing.getStepZ() * cell.dz();
        return new BlockPos(x, y, z);
    }

    /** Every body cell in world coordinates, core included. */
    public static List<BlockPos> positions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(CELL_COUNT);
        for (Cell cell : CELLS) result.add(position(core, facing, cell));
        return result;
    }

    /** The five port cells of the vessel, core included when it is the bottom port. */
    public static List<BlockPos> ports(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(PORT_COUNT);
        for (Cell cell : CELLS) if (cell.port()) result.add(position(core, facing, cell));
        return result;
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        return ports(core, facing).contains(pos);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor is replaceable. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (Cell cell : CELLS) {
            BlockPos pos = position(core, facing, cell);
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) {
                return false;
            }
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Fills the 407 non-core cells with invisible parts, exactly like {@code fillSpace}. */
    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (Cell cell : CELLS) {
            BlockPos pos = position(core, facing, cell);
            if (pos.equals(core)) continue;
            level.setBlock(pos, IcfRegistration.ICF_PART.get().defaultBlockState()
                    .setValue(IcfPartBlock.DX, cell.dx() + HALF_WIDTH)
                    .setValue(IcfPartBlock.DY, cell.y())
                    .setValue(IcfPartBlock.DZ, cell.dz() + 2)
                    .setValue(IcfPartBlock.PORT, cell.port())
                    .setValue(IcfPartBlock.FACING, facing), 3);
        }
    }

    /**
     * Removes the parts belonging to a core. The {@code DISMANTLING} guard keeps a nested core
     * destruction from recursing through the part removal.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        Direction facing = Direction.NORTH;
        if (level.hasChunkAt(core)) {
            BlockState coreState = level.getBlockState(core);
            if (coreState.is(IcfRegistration.ICF.get())) facing = coreState.getValue(IcfReactorBlock.FACING);
        }
        dismantle(level, core, destroyCore, facing);
    }

    /** Facing-aware dismantle: the scan follows the placement frame (dummyable3 fix). */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, Direction facing) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        BlockPos key = core.immutable();
        if (!active.add(key)) return;
        try {
            if (destroyCore && level.getBlockState(core).is(IcfRegistration.ICF.get())) {
                level.destroyBlock(core, true);
            }
            for (BlockPos pos : positions(core, facing)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(IcfRegistration.ICF_PART.get()) && IcfPartBlock.core(pos, state).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(key);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /** {@code TileEntityICFStruct}'s component check, body cells only. */
    public static boolean matchesComponents(Level level, BlockPos core, Direction facing) {
        for (Cell cell : CELLS) {
            if (cell.dx() == 0 && cell.y() == 0 && cell.dz() == 0) continue;
            BlockPos pos = position(core, facing, cell);
            BlockState state = level.getBlockState(pos);
            if (!state.is(IcfRegistration.ICF_COMPONENT.get())) return false;
            if (state.getValue(IcfComponentBlock.VARIANT) != componentVariant(cell.dx(), cell.y(), cell.dz())) return false;
        }
        return true;
    }
}
