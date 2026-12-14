package com.hbm.port.machine.turbinereformer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of the original {@code MachineCatalyticReformer}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 1, 1, 2, 2}} with placement offset 1, but the block
 * adds two {@code MultiblockHandlerXR} boxes that are anchored to the clicked cell instead of the
 * core: {@code {3, -3, 1, 0, -1, 2}} and {@code {6, -3, 1, 1, 2, 0}}. The resulting structure is
 * a 5 x 3 x 3 base, a four-cell band at y + 3 and a 3 x 4 x 3 stack at y + 3..6, 85 cells in
 * total. {@code MultiblockHandlerXR.rotate} only transposes the horizontal extents, so the volume
 * stays 85 for every facing.</p>
 *
 * <p>The tile's own port table ({@link #ports}) is six cells: the four diagonal cells of the front
 * and back faces plus the two lateral cells of the core layer, exactly
 * {@code TileEntityMachineCatalyticReformer.getPorts()}. The block's {@code getAllPorts} table
 * ({@link #blockConnectors}) names a different set that only overlaps in the two lateral cells;
 * those were the {@code makeExtra} proxies, while the tile created its fluid and power nodes on
 * the six {@link #ports} cells. The port uses the tile table for the network proxies and keeps the
 * block table for documentation and tests.</p>
 */
public final class ReformerLayout {
    /** {@code MachineCatalyticReformer.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {2, 0, 1, 1, 2, 2};
    /** {@code MachineCatalyticReformer.getAllDimensions()[1]}, anchored to the clicked cell. */
    public static final int[] EXTRA_1 = {3, -3, 1, 0, -1, 2};
    /** {@code MachineCatalyticReformer.getAllDimensions()[2]}, anchored to the clicked cell. */
    public static final int[] EXTRA_2 = {6, -3, 1, 1, 2, 0};
    /** {@code getOffset()}: the anchor is one block in front of the core. */
    public static final int OFFSET = 1;
    /** Largest horizontal part offset from the core, used by the part-state encoding. */
    public static final int RADIUS = 2;
    /** Highest part offset above the core, from {@code {6, -3, ...}} plus the shift. */
    public static final int HEIGHT = 6;
    /** 45 base cells + 4 band cells + 36 stack cells. */
    public static final int VOLUME = 85;
    /** {@code getAllPorts} table, in the original north-facing reference frame. */
    private static final int[][] BLOCK_PORT_TABLE = {
            {2, 0, Direction.EAST.get3DDataValue()},
            {-2, 0, Direction.WEST.get3DDataValue()},
            {1, 1, Direction.SOUTH.get3DDataValue()},
            {-1, 1, Direction.SOUTH.get3DDataValue()},
            {1, -1, Direction.NORTH.get3DDataValue()},
            {-1, -1, Direction.NORTH.get3DDataValue()}
    };

    private ReformerLayout() { }

    /** {@code getDimensions()} in the original order: up, down, north, south, west, east. */
    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    /** {@code getAllDimensions()}, verbatim. */
    public static int[][] allDimensions() {
        return new int[][]{DIMENSIONS.clone(), EXTRA_1.clone(), EXTRA_2.clone()};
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

    /** The base box, which is anchored to the core. */
    public static List<BlockPos> basePositions(BlockPos core, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        addBox(result, core, DIMENSIONS, facing);
        return List.copyOf(result);
    }

    /** The two extra boxes, which are anchored to the clicked cell, exactly like the original. */
    public static List<BlockPos> extraPositions(BlockPos anchor, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>();
        addBox(result, anchor, EXTRA_1, facing);
        addBox(result, anchor, EXTRA_2, facing);
        return List.copyOf(result);
    }

    /** Every cell of the three boxes around the core, base first. */
    public static List<BlockPos> occupiedPositions(BlockPos core, BlockPos anchor, Direction facing) {
        Set<BlockPos> result = new LinkedHashSet<>(basePositions(core, facing));
        result.addAll(extraPositions(anchor, facing));
        return List.copyOf(result);
    }

    /**
     * {@code MultiblockHandlerXR.rotate}: the reference frame is facing south, the six values are
     * ordered up, down, north, south, west, east. The loop bounds are the original ones
     * ({@code -rot[4] .. rot[5]} on X, {@code -rot[2] .. rot[3]} on Z).
     */
    public static int[] rotate(int[] dims, Direction facing) {
        return switch (facing) {
            case SOUTH -> dims.clone();
            case NORTH -> new int[]{dims[0], dims[1], dims[3], dims[2], dims[5], dims[4]};
            case EAST -> new int[]{dims[0], dims[1], dims[5], dims[4], dims[2], dims[3]};
            case WEST -> new int[]{dims[0], dims[1], dims[4], dims[5], dims[3], dims[2]};
            default -> throw new IllegalArgumentException("Facing must be horizontal");
        };
    }

    private static void addBox(Set<BlockPos> out, BlockPos origin, int[] dims, Direction facing) {
        int[] rot = rotate(dims, facing);
        for (int x = -rot[4]; x <= rot[5]; x++) {
            for (int y = -rot[1]; y <= rot[0]; y++) {
                for (int z = -rot[2]; z <= rot[3]; z++) out.add(origin.offset(x, y, z));
            }
        }
    }

    /** {@code TileEntityMachineCatalyticReformer.getPorts()}, in declaration order. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        Direction rot = facing.getClockWise();
        Direction back = facing.getOpposite();
        return List.of(
                new Port(core.relative(facing).relative(rot), facing),
                new Port(core.relative(facing).relative(rot.getOpposite()), facing),
                new Port(core.relative(back).relative(rot), back),
                new Port(core.relative(back).relative(rot.getOpposite()), back),
                new Port(core.relative(rot, 2), rot),
                new Port(core.relative(rot.getOpposite(), 2), rot.getOpposite())
        );
    }

    /**
     * {@code MachineCatalyticReformer.getAllPorts(ForgeDirection)}: {@code rotatePorts} of the
     * original table, with the rotation reference frame being the clicked cell. The result is
     * core-relative because the table itself already subtracts the placement offset.
     */
    public static List<Port> blockConnectors(BlockPos core, Direction facing) {
        Direction rot = facing.getClockWise();
        List<Port> result = new ArrayList<>(BLOCK_PORT_TABLE.length);
        for (int[] entry : BLOCK_PORT_TABLE) {
            int x = entry[0] * rot.getStepX() + entry[1] * facing.getStepX();
            int z = entry[0] * rot.getStepZ() + entry[1] * facing.getStepZ();
            Direction face = Direction.from3DDataValue(entry[2]);
            int fx = face.getStepX() * rot.getStepX() + face.getStepZ() * facing.getStepX();
            int fz = face.getStepX() * rot.getStepZ() + face.getStepZ() * facing.getStepZ();
            Direction rotated = fz > 0 ? Direction.SOUTH : fz < 0 ? Direction.NORTH : fx > 0 ? Direction.EAST : Direction.WEST;
            result.add(new Port(core.offset(x, 0, z), rotated));
        }
        return List.copyOf(result);
    }

    /** True when the position is one of the tile's six port cells. */
    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /**
     * Port of {@code MachineCatalyticReformer.checkRequirement}: the base box plus both extra
     * boxes, skipping the clicked cell which the item is about to replace.
     */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : basePositions(core, facing)) {
            if (!isFree(level, pos, anchor)) return false;
        }
        for (BlockPos pos : extraPositions(anchor, facing)) {
            if (!isFree(level, pos, anchor)) return false;
        }
        return true;
    }

    private static boolean isFree(Level level, BlockPos pos, BlockPos anchor) {
        if (pos.equals(anchor)) return true;
        if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        return level.getBlockState(pos).canBeReplaced();
    }

    /** Port position plus the direction pointing away from the machine. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }
}
