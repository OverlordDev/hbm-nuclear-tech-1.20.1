package com.hbm.port.machine.slopperradiolysis;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry of {@code MachineOreSlopper}.
 *
 * <p>The original {@code getDimensions()} is {@code {3, 0, 3, 3, 1, 1}} with placement offset 3.
 * Under the rotated dimension table this is a 7 x 3 x 4 box: three blocks along the facing axis in
 * each direction, one block to either side and three blocks up. The clicked block becomes the far
 * face, so the core sits three blocks in front of it, exactly like
 * {@code BlockDummyable#onBlockPlacedBy} with {@code o = -getOffset()}.</p>
 *
 * <p>The eight block ports are {@code MachineOreSlopper.getAllPorts}: the two core-level end cells,
 * the two core-level side cells and the two side cells two blocks in front of and behind the core.</p>
 */
final class OreSlopperLayout {
    /** {@code MachineOreSlopper.getDimensions()}: up, down, north, south, west, east. */
    static final int[] DIMENSIONS = {3, 0, 3, 3, 1, 1};
    /** {@code MachineOreSlopper.getOffset()}. */
    static final int OFFSET = 3;
    static final int LENGTH = 3;
    static final int WIDTH = 1;
    static final int HEIGHT = 3;
    static final int VOLUME = 7 * 3 * 4;

    private OreSlopperLayout() { }

    /** {@code BlockDummyable.onBlockPlacedBy}: core = anchor in front of the player by the offset. */
    static BlockPos coreFromAnchor(BlockPos anchor, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Facing must be horizontal");
        return anchor.relative(facing.getOpposite(), OFFSET);
    }

    /** Every cell of the 7 x 3 x 4 box, core first. */
    static List<BlockPos> occupiedPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(VOLUME);
        result.add(core);
        Direction rot = facing.getClockWise();
        for (int y = 0; y <= HEIGHT; y++) {
            for (int along = -LENGTH; along <= LENGTH; along++) {
                for (int side = -WIDTH; side <= WIDTH; side++) {
                    BlockPos pos = core.relative(facing, along).relative(rot, side).above(y);
                    if (!pos.equals(core)) result.add(pos);
                }
            }
        }
        return List.copyOf(result);
    }

    /** {@code MachineOreSlopper.getAllPorts}, rotated by the facing. */
    static List<Port> ports(BlockPos core, Direction facing) {
        Direction rot = facing.getClockWise();
        return List.of(
                new Port(core.relative(facing, 3), facing),
                new Port(core.relative(facing, -3), facing.getOpposite()),
                new Port(core.relative(rot, 1), rot),
                new Port(core.relative(rot, -1), rot.getOpposite()),
                new Port(core.relative(facing, 2).relative(rot, 1), rot),
                new Port(core.relative(facing, 2).relative(rot, -1), rot.getOpposite()),
                new Port(core.relative(facing, -2).relative(rot, 1), rot),
                new Port(core.relative(facing, -2).relative(rot, -1), rot.getOpposite()));
    }

    /** The eight port cells without duplicates, in port order. */
    static List<BlockPos> portPositions(BlockPos core, Direction facing) {
        List<BlockPos> result = new ArrayList<>(8);
        for (Port port : ports(core, facing)) if (!result.contains(port.pos())) result.add(port.pos());
        return List.copyOf(result);
    }

    /** {@code MultiblockHandlerXR.checkSpace}: every cell except the clicked anchor is replaceable. */
    static boolean canPlace(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : occupiedPositions(core, facing)) {
            if (pos.equals(anchor)) continue;
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    /** Port position plus the direction pointing away from the machine. */
    record Port(BlockPos pos, Direction side) {
        Port {
            pos = pos.immutable();
        }
    }
}
