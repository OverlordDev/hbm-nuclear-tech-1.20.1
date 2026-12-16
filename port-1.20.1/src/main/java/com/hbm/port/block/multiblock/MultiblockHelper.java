package com.hbm.port.block.multiblock;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.api.multiblock.IMultiblock;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Port of the {@code BlockDummyable} runtime helpers: {@code findCore} (the metadata walk),
 * {@code destroyIfOrphan} from {@code onNeighborBlockChange}, the {@code breakBlock} dismantle
 * chain and the {@code safeRem} re-entrancy guard. Works through {@link IDummyPart}, so the older
 * slice-local shell blocks and the generic {@link DummyBlock} share one implementation.
 */
public final class MultiblockHelper {
    private static final ThreadLocal<Boolean> SAFE_REM = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private MultiblockHelper() { }

    /** Original {@code BlockDummyable.safeRem}: nested removals during a dismantle do not recurse. */
    public static boolean isSafeRemove() { return SAFE_REM.get(); }

    public static boolean enterSafeRemove() {
        boolean previous = SAFE_REM.get();
        SAFE_REM.set(Boolean.TRUE);
        return previous;
    }

    public static void exitSafeRemove(boolean previous) {
        SAFE_REM.set(previous);
        if (!previous) SAFE_REM.remove();
    }

    /**
     * {@code BlockDummyable.findCore}: walks shell states back to the core. A core cell (not a
     * dummy part) returns itself; a broken chain or a cycle returns {@code null}, like the
     * original visited-position guard.
     */
    @Nullable
    public static BlockPos findCore(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        Set<BlockPos> visited = new HashSet<>();
        BlockPos current = pos.immutable();
        while (true) {
            BlockState state = level.getBlockState(current);
            if (!(state.getBlock() instanceof IDummyPart part)) return current;
            if (!visited.add(current)) return null;
            BlockPos next = part.coreOf(current, state);
            if (next == null || next.equals(current)) return null;
            current = next.immutable();
            if (!level.hasChunkAt(current)) return null;
        }
    }

    /** The core block entity for any cell of the machine, or {@code null} when there is no core. */
    @Nullable
    public static BlockEntity getCoreEntity(Level level, BlockPos pos) {
        BlockPos core = findCore(level, pos);
        return core == null ? null : level.getBlockEntity(core);
    }

    /**
     * {@code BlockDummyable.onNeighborBlockChange} + {@code destroyIfOrphan}: when the step toward
     * the core no longer lands on the core block (and every chunk around is loaded, the original
     * border precaution), the orphan shell is removed without drops. Legacy monoblocks are
     * promoted to a lone core instead, via {@link IDummyPart#isLegacyMonoblock()}.
     */
    public static void destroyIfOrphan(Level level, BlockPos pos, IDummyPart part) {
        if (level.isClientSide || isSafeRemove()) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IDummyPart)) return;
        BlockPos core = part.coreOf(pos, state);
        if (core == null || !level.hasChunkAt(core)) return;
        BlockState coreState = level.getBlockState(core);
        Block expected = part.coreBlock();
        boolean intact = expected != null ? coreState.is(expected) : coreState.getBlock() instanceof IMultiblock
                || !(coreState.getBlock() instanceof IDummyPart) && !coreState.isAir();
        if (intact) return;
        if (!chunksAroundLoaded(level, pos)) return;
        if (part.isLegacyMonoblock()) {
            promoteMonoblock(level, pos, expected, state);
        } else {
            level.removeBlock(pos, false);
        }
    }

    private static boolean chunksAroundLoaded(Level level, BlockPos pos) {
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (!level.hasChunkAt(pos.offset(x, y, z))) return false;
        }
        return true;
    }

    /** Original {@code fixLegacyMonoblock}: the cell becomes a lone core with its effective rotation kept. */
    private static void promoteMonoblock(Level level, BlockPos pos, @Nullable Block coreBlock, BlockState state) {
        boolean previous = enterSafeRemove();
        try {
            if (coreBlock != null && !state.is(coreBlock)) level.setBlock(pos, coreBlock.defaultBlockState(), 3);
        } finally {
            exitSafeRemove(previous);
        }
    }

    /**
     * {@code BlockDummyable.breakBlock} chain for IMultiblock cores: removes every shell cell of
     * the machine and optionally destroys the core. {@code destroyCore} (a shell was broken) drops
     * the core loot once and spills a container core's contents once, like the original chain
     * ending in the core's {@code breakBlock}; a broken core only removes its shells because its
     * own loot is already being produced. {@code knownCoreState} is the state handed to
     * {@code onRemove}, since 1.20 has already replaced the cell by then.
     */
    public static void dismantle(Level level, BlockPos core, Block coreBlock, @Nullable Block dummyBlock,
            boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (level.isClientSide || !level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        boolean previous = enterSafeRemove();
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.is(coreBlock) && dummyBlock instanceof IDummyPart part && coreBlock instanceof IMultiblock multiblock
                    && multiblock.shape() != null) {
                Direction facing = coreState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                        ? coreState.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
                for (BlockPos pos : multiblock.shape().occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(dummyBlock) && core.equals(part.coreOf(pos, partState))) level.removeBlock(pos, false);
                }
            }
            if (level.getBlockState(core).is(coreBlock)) {
                if (destroyCore) {
                    if (level.getBlockEntity(core) instanceof Container container) Containers.dropContents(level, core, container);
                    level.destroyBlock(core, true);
                } else {
                    level.removeBlock(core, false);
                }
            }
        } finally {
            exitSafeRemove(previous);
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /** Redstone query forwarded from a shell cell to its core, like the original TE-backed output. */
    public static int signal(Level level, BlockPos pos, @Nullable Direction side, boolean direct) {
        BlockPos core = findCore(level, pos);
        if (core == null || core.equals(pos)) return 0;
        BlockState coreState = level.getBlockState(core);
        return direct ? coreState.getBlock().getDirectSignal(coreState, level, core, side)
                : coreState.getBlock().getSignal(coreState, level, core, side);
    }

    /** Original placement scheduled block updates at +1 and +2 ticks on the anchor; the port schedules the orphan check there. */
    public static void schedulePlacementChecks(ServerLevel level, BlockPos anchor) {
        level.scheduleTick(anchor, level.getBlockState(anchor).getBlock(), 1);
    }
}
