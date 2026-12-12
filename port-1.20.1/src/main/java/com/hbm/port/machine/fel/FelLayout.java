package com.hbm.port.machine.fel;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Placement geometry of the original {@code MachineFEL}.
 *
 * <p>{@code getDimensions()} is {@code {2, 0, 4, 2, 1, 1}} with placement offset 2, i.e. the core
 * sits on the bottom layer of a 7 x 3 x 3 volume that reaches four blocks behind and two blocks in
 * front of the core. The core is placed two blocks behind the clicked anchor, exactly like
 * {@code BlockDummyable.onBlockPlacedBy}. Every volume cell except the core is an invisible dummy;
 * the original {@code createNewTileEntity} returns the FEL for metadata 12..15 and a
 * {@code TileEntityProxyEnergy} for every 6..11, so the energy port is the only dummy with a
 * block entity.</p>
 *
 * <p>{@code getPorts()} is {@code PortDef.make(x - 4 * dir, y + 1, z - 4 * dir, dir.getOpposite())}:
 * one power port at the middle layer of the back end. {@code getAllPorts} highlights the same cell
 * as {@code {0, 1, -4}} in the facing frame.</p>
 */
public final class FelLayout {
    /** {@code getDimensions()}: up, down, forward, backward, left, right. */
    public static final int[] DIMENSIONS = {2, 0, 4, 2, 1, 1};
    /** {@code getOffset()}. */
    public static final int OFFSET = 2;
    /** {@code getDimensions()[0]}: two blocks above the core. */
    public static final int HEIGHT = 2;
    /** {@code getDimensions()[2]}: four blocks behind the core. */
    public static final int BACK = 4;
    /** {@code getDimensions()[3]}: two blocks in front of the core. */
    public static final int FRONT = 2;
    /** {@code getDimensions()[4]}/{@code [5]}: one block to each side. */
    public static final int SIDE = 1;
    /** 7 x 3 x 3 cells. */
    public static final int VOLUME = (BACK + FRONT + 1) * (SIDE * 2 + 1) * (HEIGHT + 1);
    /** {@code TileEntityFEL}'s scan limit: {@code int range = 24}. */
    public static final int BEAM_RANGE = 24;
    /** The original beam loop starts at {@code i = 3}. */
    public static final int BEAM_START = 3;
    /** A SILEX is only re-lasered at or beyond five blocks, {@code i >= 5}. */
    public static final int SILEX_MIN_DISTANCE = 5;

    private FelLayout() { }

    public static int[] dimensions() {
        return DIMENSIONS.clone();
    }

    public static int offset() {
        return OFFSET;
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = clicked anchor - offset * facing. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the multiblock, core included. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        List<BlockPos> result = new ArrayList<>(VOLUME);
        for (int y = 0; y <= HEIGHT; y++) {
            for (int depth = -BACK; depth <= FRONT; depth++) {
                for (int side = -SIDE; side <= SIDE; side++) {
                    result.add(core.relative(facing, depth).relative(lateral, side).above(y));
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code TileEntityFEL.getPorts()}: the middle layer of the back end, pointing backwards. */
    public static Port energyPort(BlockPos core, Direction facing) {
        return new Port(core.relative(facing.getOpposite(), BACK).above(1), facing.getOpposite());
    }

    /** {@code getAllPorts(dir)}: the same cell as {@code {0, 1, -4}}. */
    public static List<Port> highlightPorts(BlockPos core, Direction facing) {
        return List.of(energyPort(core, facing));
    }

    public static boolean isPort(BlockPos core, Direction facing, BlockPos pos) {
        return energyPort(core, facing).pos().equals(pos);
    }

    /** The {@code i}-th beam cell: {@code (x + dir * i, y + 1, z + dir * i)}. */
    public static BlockPos beamCell(BlockPos core, Direction facing, int distance) {
        return core.relative(facing, distance).above(1);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every occupied cell except the anchor must be free. */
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
