package com.hbm.port.machine.oven;

import com.hbm.port.machine.firebox.FireboxLayout;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared 3 x 3 x 1 dummy-block handling for the heater oven and ash pit. Both use the original
 * {@code MultiblockHandlerXR} dimensions {0, 0, 1, 1, 1, 1} with offset 1, so the layout of the
 * firebox is reused unchanged.
 */
public final class OvenMultiblock {
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private OvenMultiblock() { }

    public static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : FireboxLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = OvenRegistration.OVEN_PART.get().defaultBlockState()
                    .setValue(OvenPartBlock.DX, pos.getX() - core.getX() + 1)
                    .setValue(OvenPartBlock.DZ, pos.getZ() - core.getZ() + 1);
            level.setBlock(pos, part, 3);
        }
    }

    /** Removes every part of the structure; a guard keeps the nested core removal from recursing. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore) {
                BlockState coreState = level.getBlockState(core);
                if (coreState.is(OvenRegistration.HEATER_OVEN.get()) || coreState.is(OvenRegistration.ASHPIT.get())) {
                    level.destroyBlock(core, true);
                }
            }
            for (BlockPos pos : FireboxLayout.occupiedPositions(core)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(OvenRegistration.OVEN_PART.get()) && OvenPartBlock.core(pos, state).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
