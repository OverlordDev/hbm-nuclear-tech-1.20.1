package com.hbm.port.block.legacy3;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.multiblock.MultiblockHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible shell cell of the ported dummyable machines; renders nothing, carries a link to the
 * core. Migrated to the shared {@link IDummyPart} layer: the original dummy metadata walk is the
 * stored core link here, with orphan removal on neighbor change (suppressed while building).
 */
public class Legacy3PartBlock extends BaseEntityBlock implements IDummyPart {
    public Legacy3PartBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Legacy3PartEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Legacy3PartEntity part) || part.corePos() == null) return InteractionResult.PASS;
        BlockPos core = part.corePos();
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        BlockState coreState = level.getBlockState(core);
        if (coreState.getBlock() instanceof Legacy3MultiblockBlock block) {
            return block.handleUse(level, core, coreState, player, hand, pos);
        }
        return InteractionResult.PASS;
    }

    /**
     * The core link lives in {@link Legacy3PartEntity} (set at fill time), not in this stateless
     * block state, so the generic state-only walk cannot resolve it; {@code coreOf} returns the
     * cell itself and callers that need the core use the entity (as {@code use}/{@code onRemove}
     * already do). One shell block serves all four legacy3 cores.
     */
    @Override
    public BlockPos coreOf(BlockPos pos, BlockState state) {
        return pos;
    }

    @Override @Nullable public Block coreBlock() { return null; }

    /** {@code BlockDummyable.onNeighborBlockChange}: an unlinked or orphaned shell removes itself. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        if (level.isClientSide || Legacy3MultiblockBlock.BUILDING.get() || MultiblockHelper.isSafeRemove()) return;
        if (!(level.getBlockEntity(pos) instanceof Legacy3PartEntity part) || part.corePos() == null) {
            if (level.hasChunkAt(pos)) level.removeBlock(pos, false);
            return;
        }
        BlockPos core = part.corePos();
        if (level.hasChunkAt(core) && !level.getBlockState(core).is(Legacy3Registration.LEGACY3_PART.get())
                && level.getBlockState(core).getBlock() instanceof Legacy3MultiblockBlock) return;
        if (level.hasChunkAt(core) && level.getBlockState(core).isAir()) level.removeBlock(pos, false);
    }

    @Override public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return entitySignal(level, pos, side, false);
    }

    @Override public int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return entitySignal(level, pos, side, true);
    }

    private static int entitySignal(net.minecraft.world.level.BlockGetter level, BlockPos pos, @Nullable Direction side, boolean direct) {
        if (!(level instanceof Level l) || !(l.getBlockEntity(pos) instanceof Legacy3PartEntity part) || part.corePos() == null) return 0;
        BlockState coreState = l.getBlockState(part.corePos());
        if (!(coreState.getBlock() instanceof Legacy3MultiblockBlock)) return 0;
        return direct ? coreState.getBlock().getDirectSignal(coreState, l, part.corePos(), side)
                : coreState.getBlock().getSignal(coreState, l, part.corePos(), side);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && !Legacy3MultiblockBlock.BUILDING.get()
                && level.getBlockEntity(pos) instanceof Legacy3PartEntity part && part.corePos() != null) {
            Legacy3MultiblockBlock.dismantle(level, part.corePos(), true, null);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
