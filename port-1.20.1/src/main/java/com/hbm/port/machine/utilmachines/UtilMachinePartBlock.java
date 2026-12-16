package com.hbm.port.machine.utilmachines;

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
 * Invisible shell block of a ported {@code BlockDummyable} machine. The state stores the cell's
 * offset from the core, so the core can be found without the placement facing, exactly like the
 * original dummy metadata.
 *
 * <p>Only the port cells carry a block entity. The original upgraded exactly those cells with
 * {@code makeExtra} to a {@code TileEntityProxyCombo}; the other shells have no block entity and
 * cannot connect, which is what keeps a duct from attaching to an arbitrary hull cell.</p>
 */
public abstract class UtilMachinePartBlock extends BaseEntityBlock implements UtilMachinePart {
    protected UtilMachinePartBlock(Properties properties) {
        super(properties);
    }

    public abstract UtilMachineShape shape();

    public abstract Block coreBlock();

    /** Whether this shell is one of the original {@code makeExtra} port cells. */
    protected boolean isPort(BlockState state) { return false; }

    /** The port block entity for a port cell; {@code null} when the machine has none. */
    @Nullable protected BlockEntity createPortEntity(BlockPos pos, BlockState state) { return null; }

    /** Whether right-clicking a shell opens the core menu. */
    protected boolean hasMenu() { return true; }

    /**
     * Whether every shell carries a proxy entity, like originals whose
     * {@code createNewTileEntity} returns a combo proxy for all dummy metadata (combination oven).
     * Default keeps the {@code makeExtra}-only port cells.
     */
    protected boolean proxyOnAllDummies() { return false; }

    @Override public boolean isExtra(BlockState state) { return this.isPort(state); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan shell removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    /** Redstone queries on a shell answer with the core block's output. */
    @Override public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, false) : 0;
    }

    @Override public int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, true) : 0;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.isPort(state) || this.proxyOnAllDummies() ? this.createPortEntity(pos, state) : null;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = this.coreOf(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(coreBlock())) return InteractionResult.PASS;
        if (!this.hasMenu()) return InteractionResult.PASS;
        return UtilMachinesMultiblock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                UtilMachinesMultiblock.dismantle(level, this.coreOf(pos, state), true, null, this.shape(), coreBlock(), this);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
