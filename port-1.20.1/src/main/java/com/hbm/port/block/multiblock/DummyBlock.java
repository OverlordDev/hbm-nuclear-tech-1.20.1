package com.hbm.port.block.multiblock;

import com.hbm.port.api.multiblock.IDummyPart;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Generic invisible shell block of a dummyable multiblock, the 1.20 counterpart of the original
 * dummy metadata cells (meta 0-5, and 6-11 for {@code makeExtra} port cells). Subclasses keep
 * their slice state (core offsets, facing, port flag); the shared behavior lives here and in
 * {@link MultiblockHelper}: interaction resolves to the core, breaking any cell dismantles the
 * whole machine with a single core drop, neighbor changes remove orphans, scheduled placement
 * ticks re-check orphanhood, and redstone queries forward to the core block.
 */
public abstract class DummyBlock extends Block implements IDummyPart {

    protected DummyBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    /** Original {@code getRenderType() == -1} / {@code isOpaqueCube() == false} for dummy cells. */
    @Override public boolean propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override public boolean useShapeForLightOcclusion(BlockState state) { return false; }

    /** Dummy cells never drop anything themselves; the single core drop comes from the core loot. */
    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of();
    }

    /** {@code standardOpenBehavior} family: every interaction is redirected to the core block. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = MultiblockHelper.findCore(level, pos);
        if (core == null || core.equals(pos)) return InteractionResult.PASS;
        BlockState coreState = level.getBlockState(core);
        Block coreBlock = this.coreBlock();
        if (coreBlock == null || !coreState.is(coreBlock)) return InteractionResult.PASS;
        BlockHitResult retargeted = new BlockHitResult(hit.getLocation(), hit.getDirection(), core, hit.getType() == HitResult.Type.MISS);
        return coreBlock.use(coreState, level, core, player, hand, retargeted);
    }

    /** {@code BlockDummyable.onNeighborBlockChange}: remove orphan shells. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    /** The +1/+2 tick updates scheduled by the original placement re-check orphanhood here. */
    @Override
    public void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    /** {@code BlockDummyable.breakBlock}: breaking a shell destroys the whole machine with the core drop. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !moving && !level.isClientSide && !MultiblockHelper.isSafeRemove()) {
            Block coreBlock = this.coreBlock();
            if (coreBlock != null) {
                BlockPos core = this.coreOf(pos, state);
                if (core != null && level.hasChunkAt(core)) {
                    MultiblockHelper.dismantle(level, core, coreBlock, this, true, null);
                }
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** Core-sourced redstone output is visible through every shell cell, as with the original TE. */
    @Override public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, false) : 0;
    }

    @Override public int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, true) : 0;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state;
    }

}
