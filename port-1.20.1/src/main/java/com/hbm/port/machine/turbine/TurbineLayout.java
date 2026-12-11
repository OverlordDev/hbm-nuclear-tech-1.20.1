package com.hbm.port.machine.turbine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineIndustrialTurbine}:
 * {@code MultiblockHandlerXR} dimensions {2, 0, 3, 3, 1, 1} with placement offset 3.
 *
 * <p>The dimensions are up 2, down 0, north 3, south 3, west 1 and east 1, so the filled volume is
 * 7 blocks along the facing axis (3 in front of and 3 behind the core), 3 blocks across and 3
 * blocks high. The core sits in the middle of the 7 x 3 footprint on the bottom layer and the
 * clicked block becomes the front-middle block, three blocks in front of the core, exactly like
 * {@code BlockDummyable.onBlockPlacedBy} with {@code o = -getOffset()}.</p>
 *
 * <p>The original {@code getAllPorts(ForgeDirection)} rotates an anchor-relative table by the
 * facing direction and then subtracts the placement offset again; the net positions are the seven
 * core-relative cells exposed by {@link #fluidPorts} and {@link #powerPorts}, with the outward
 * direction of each face. Fluid ports are the two lateral blocks of the front face, the two
 * lateral blocks one block in front of the rear face, and the top-centre block of both rows. The
 * power port is the centre of the rear face, one block up. This matches
 * {@code TileEntityMachineIndustrialTurbine.getFluidPorts()}/{@code getPowerPorts()} and the
 * rotation of {@code BlockDummyable.rotatePorts}.</p>
 */
public final class TurbineLayout {
    /** {@code dimensions[2]} (north) and {@code dimensions[3]} (south). */
    public static final int DEPTH = 3;
    /** {@code dimensions[4]} (west) and {@code dimensions[5]} (east). */
    public static final int LATERAL_RADIUS = 1;
    /** {@code dimensions[0]} (up); down is 0. */
    public static final int HEIGHT = 2;
    /** Every cell of the 7 x 3 x 3 volume. */
    public static final int VOLUME = (DEPTH * 2 + 1) * (LATERAL_RADIUS * 2 + 1) * (HEIGHT + 1);
    /** {@code getOffset()}: the anchor is this many blocks in front of the core. */
    public static final int OFFSET = 3;

    private TurbineLayout() { }

    /** {@code getDimensions()} in the original order: up, down, north, south, west, east. */
    public static int[] dimensions() {
        return new int[] {HEIGHT, 0, DEPTH, DEPTH, LATERAL_RADIUS, LATERAL_RADIUS};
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

    /**
     * {@code ForgeDirection.getOrientation(meta - offset).getRotation(UP)}: in 1.7.10 NORTH rotates
     * to EAST, which is {@link Direction#getClockWise()} in 1.20.1.
     */
    public static Direction lateral(Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return facing.getClockWise();
    }

    /** Every cell of the volume, with the facing axis as the 7-block axis. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int dy = 0; dy <= HEIGHT; dy++) {
            for (int depth = -DEPTH; depth <= DEPTH; depth++) {
                for (int lat = -LATERAL_RADIUS; lat <= LATERAL_RADIUS; lat++) {
                    result.add(core.relative(facing, depth).relative(lateral, lat).above(dy));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code TileEntityMachineIndustrialTurbine.getFluidPorts()}: six core-relative port faces. */
    public static List<Port> fluidPorts(BlockPos core, Direction facing) {
        Direction lateral = lateral(facing);
        return List.of(
                new Port(core.relative(facing, DEPTH).relative(lateral), lateral),
                new Port(core.relative(facing, DEPTH).relative(lateral.getOpposite()), lateral.getOpposite()),
                new Port(core.relative(facing, -1).relative(lateral), lateral),
                new Port(core.relative(facing, -1).relative(lateral.getOpposite()), lateral.getOpposite()),
                new Port(core.relative(facing, DEPTH).above(HEIGHT), Direction.UP),
                new Port(core.relative(facing, -1).above(HEIGHT), Direction.UP)
        );
    }

    /** {@code TileEntityMachineIndustrialTurbine.getPowerPorts()}: rear face, one block up. */
    public static List<Port> powerPorts(BlockPos core, Direction facing) {
        return List.of(new Port(core.relative(facing, -DEPTH).above(1), facing.getOpposite()));
    }

    /** Both groups in the original order: all seven original {@code getAllPorts} cells. */
    public static List<Port> ports(BlockPos core, Direction facing) {
        List<Port> result = new ArrayList<>(7);
        result.addAll(fluidPorts(core, facing));
        result.addAll(powerPorts(core, facing));
        return List.copyOf(result);
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        for (Port port : ports(core, facing)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /**
     * Port of {@code MultiblockHandlerXR.checkSpace}: every occupied position except the clicked
     * anchor must be replaceable. The anchor is skipped because the item is about to replace it;
     * the core is checked and must be free.
     */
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
