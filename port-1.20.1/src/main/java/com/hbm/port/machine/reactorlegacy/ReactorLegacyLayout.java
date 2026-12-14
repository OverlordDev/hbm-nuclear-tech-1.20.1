package com.hbm.port.machine.reactorlegacy;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared helper for the two {@code BlockDummyable} reactors. Both originals return
 * {@code getDimensions() = {2, 0, 0, 0, 0, 0}} and {@code getOffset() = 0}: the placed block is
 * the core and two invisible cells sit directly above it, one block wide in both horizontal axes.
 */
public final class ReactorLegacyLayout {
    /** Number of invisible parts above the core ({@code dim[0]}). */
    public static final int PART_COUNT = 2;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private ReactorLegacyLayout() { }

    /** {@code MultiblockHandlerXR.checkSpace} for a 1 x 1 x 3 column. */
    public static boolean canPlace(Level level, BlockPos core) {
        for (int dy = 1; dy <= PART_COUNT; dy++) {
            if (!level.getBlockState(core.above(dy)).canBeReplaced()) return false;
        }
        return true;
    }

    /** {@code MultiblockHandlerXR.fillSpace}: the two cells above the core become parts. */
    public static void createParts(Level level, BlockPos core, Block partBlock) {
        for (int dy = 1; dy <= PART_COUNT; dy++) {
            level.setBlock(core.above(dy), partBlock.defaultBlockState()
                    .setValue(ReactorLegacyPartBlock.DY, dy), 3);
        }
    }

    /** The core block of a part cell; a core cell resolves to itself. */
    public static BlockPos coreOf(BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof ReactorLegacyPartBlock) return pos.below(state.getValue(ReactorLegacyPartBlock.DY));
        return pos;
    }

    /**
     * Removes the two parts of a core. The guard keeps the nested core removal from recursing when
     * a part is broken or the core itself is destroyed.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        BlockPos key = core.immutable();
        if (!active.add(key)) return;
        try {
            if (destroyCore) {
                BlockState state = level.getBlockState(core);
                if (state.is(ReactorLegacyRegistration.MACHINE_REACTOR.get())
                        || state.is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get())) {
                    level.destroyBlock(core, true);
                }
            }
            for (int dy = 1; dy <= PART_COUNT; dy++) {
                BlockPos pos = core.above(dy);
                if (!level.hasChunkAt(pos)) continue;
                if (level.getBlockState(pos).getBlock() instanceof ReactorLegacyPartBlock) level.removeBlock(pos, false);
            }
        } finally {
            active.remove(key);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /** Opens the core menu from a core or a part; null when the core is missing. */
    public static MenuProvider coreEntity(Level level, BlockPos pos, BlockState state) {
        BlockPos core = coreOf(pos, state);
        if (!level.hasChunkAt(core)) return null;
        return level.getBlockEntity(core) instanceof MenuProvider provider ? provider : null;
    }
}
