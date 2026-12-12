package com.hbm.port.machine.fluidutil;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Shared shell helpers of the fluid utility multiblocks. */
public final class FluidUtilParts {
    /** Largest lateral/depth offset stored in the shell block state, biased by this value. */
    public static final int OFFSET_BIAS = 3;
    /** Largest upward offset stored in the shell block state. */
    public static final int MAX_DY = 8;

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private FluidUtilParts() { }

    /** Fills every occupied cell except the core with an invisible shell block. */
    public static void create(Level level, BlockPos core, Collection<BlockPos> occupied, Predicate<BlockPos> port) {
        for (BlockPos pos : occupied) {
            if (pos.equals(core)) continue;
            BlockState part = FluidUtilRegistration.FLUIDUTIL_PART.get().defaultBlockState()
                    .setValue(FluidUtilPartBlock.DX, pos.getX() - core.getX() + OFFSET_BIAS)
                    .setValue(FluidUtilPartBlock.DY, pos.getY() - core.getY())
                    .setValue(FluidUtilPartBlock.DZ, pos.getZ() - core.getZ() + OFFSET_BIAS)
                    .setValue(FluidUtilPartBlock.PORT, port.test(pos));
            level.setBlock(pos, part, 3);
        }
    }

    /**
     * Removes every shell cell of the machine at {@code core} and, when {@code destroyCore} is
     * set, the core itself with its loot and inventory contents. The scan covers the largest
     * shell (the compact compressor, radius 3) around the core; each candidate is verified against
     * the stored core position, so foreign machines in range are never touched. The guard keeps
     * the nested core removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            for (int dx = -OFFSET_BIAS; dx <= OFFSET_BIAS; dx++) {
                for (int dy = -1; dy <= MAX_DY; dy++) {
                    for (int dz = -OFFSET_BIAS; dz <= OFFSET_BIAS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(FluidUtilRegistration.FLUIDUTIL_PART.get())
                                && FluidUtilPartBlock.core(pos, partState).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }

            if (!isMachineCore(coreState.getBlock())) return;
            if (destroyCore) {
                // The core block's onRemove drops the compressor inventory exactly once.
                level.destroyBlock(core, true);
            } else if (level.getBlockState(core).getBlock() == coreState.getBlock()) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /** The four machine cores registered by this slice. */
    public static boolean isMachineCore(Block block) {
        return block == FluidUtilRegistration.PUMP_STEAM.get()
                || block == FluidUtilRegistration.PUMP_ELECTRIC.get()
                || block == FluidUtilRegistration.MACHINE_COMPRESSOR.get()
                || block == FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT.get();
    }
}
