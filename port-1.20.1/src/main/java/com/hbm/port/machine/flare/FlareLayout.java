package com.hbm.port.machine.flare;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineGasFlare}: {@code MultiblockHandlerXR}
 * dimensions {@code {11, 0, 1, 1, 1, 1}} with placement offset 1.
 *
 * <p>That is a 3 x 12 x 3 tower whose core sits on the bottom layer. The footprint is square and
 * rotation-symmetric, so the set of occupied positions is the same for every horizontal facing;
 * only the anchor moves. The block the item is used on becomes the front-middle cell of the bottom
 * layer, one block in front of the core, exactly like {@code BlockDummyable.onBlockPlacedBy}.
 * Offset 1 also matches the original {@code getOffset()}.</p>
 *
 * <p>The four ports are the four face centres of the bottom layer, i.e. the core's four horizontal
 * neighbours. Those are verbatim the four entries of {@code MachineGasFlare.getAllPorts} in the
 * core frame, and the four {@code TilePortShapes.flare} positions that
 * {@code TileEntityMachineGasFlare.getPorts()} actually connects from. The block upgraded those
 * cells with {@code makeExtra} (a {@code TileEntityProxyCombo(false, true, true)}), so both fluid
 * and power pass through every one of them.</p>
 */
public final class FlareLayout {
    /** {@code MachineGasFlare.getDimensions()}: up, down, north, south, west, east. */
    public static final int[] DIMENSIONS = {11, 0, 1, 1, 1, 1};
    /** {@code getDimensions()[0]}: eleven blocks above the core, twelve layers in total. */
    public static final int HEIGHT = 11;
    /** Horizontal radius of the 3 x 3 footprint. */
    public static final int RADIUS = 1;
    /** {@code MachineGasFlare.getOffset()}. */
    public static final int OFFSET = 1;
    /** 3 x 12 x 3 cells, core included. */
    public static final int VOLUME = 3 * (HEIGHT + 1) * 3;

    private FlareLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core is one block behind the clicked cell. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite());
    }

    /** Every cell of the 3 x 12 x 3 volume, bottom layer first. */
    public static List<BlockPos> occupiedPositions(BlockPos core) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) result.add(core.offset(x, y, z));
            }
        }
        return List.copyOf(result);
    }

    /** {@code MachineGasFlare.getAllPorts} / {@code TilePortShapes.flare}, core frame. */
    public static List<Port> ports(BlockPos core) {
        return List.of(
                new Port(core.offset(1, 0, 0), Direction.EAST),
                new Port(core.offset(-1, 0, 0), Direction.WEST),
                new Port(core.offset(0, 0, 1), Direction.SOUTH),
                new Port(core.offset(0, 0, -1), Direction.NORTH));
    }

    public static boolean isPort(BlockPos core, BlockPos pos) {
        for (Port port : ports(core)) if (port.pos().equals(pos)) return true;
        return false;
    }

    /** Port position plus the direction pointing away from the machine. */
    public record Port(BlockPos pos, Direction side) { }

    /** {@code MultiblockHandlerXR.checkSpace}: every checked cell except the anchor is replaceable. */
    public static boolean canPlace(Level level, BlockPos core, BlockPos anchor) {
        for (BlockPos pos : occupiedPositions(core)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
}
