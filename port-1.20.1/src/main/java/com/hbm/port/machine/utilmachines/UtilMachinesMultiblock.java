package com.hbm.port.machine.utilmachines;

import com.hbm.port.block.multiblock.MultiblockHelper;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;

/**
 * Shared multiblock helpers of the utility-machine slice: the ported equivalent of
 * {@code BlockDummyable.onBlockDestroyedByPlayer} / {@code standardOpenBehavior}.
 *
 * <p>Breaking any cell of a multiblock removes the whole structure. Breaking a shell also drops the
 * core and its inventory, exactly like the original {@code BlockDummyable} which always destroyed
 * the core; breaking the core only removes the shells, because the core loot is already produced by
 * the break that triggered the removal. The re-entrancy guard mirrors {@code BlockDummyable.safeRem}
 * and keeps the shell removal from recursing through every part.</p>
 */
public final class UtilMachinesMultiblock {
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private UtilMachinesMultiblock() { }

    /** {@code standardOpenBehavior}: opens the core menu unless the player is sneaking. */
    public static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof MenuProvider provider && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, provider, core);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Removes the shells and optionally the core. {@code knownCoreState} is the state passed to
     * {@code onRemove}: 1.20 replaces the block before the hook returns, so reading it back would
     * see air.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore,
            @Nullable BlockState knownCoreState, UtilMachineShape shape, Block coreBlock, Block partBlock) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        boolean previousSafeRem = MultiblockHelper.enterSafeRemove();
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.is(coreBlock) && partBlock instanceof UtilMachinePart part) {
                for (BlockPos pos : shape.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(partBlock) && part.coreOf(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (destroyCore && level.getBlockState(core).is(coreBlock)) {
                if (level.getBlockEntity(core) instanceof Container container) Containers.dropContents(level, core, container);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(coreBlock)) {
                level.removeBlock(core, false);
            }
        } finally {
            MultiblockHelper.exitSafeRemove(previousSafeRem);
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
