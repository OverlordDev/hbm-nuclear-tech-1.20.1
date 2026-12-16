package com.hbm.port.block.powergen2;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import com.hbm.port.block.multiblock.MultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Shared shell cell of the powergen2 family, on the shared dummyable layer ({@code dummyable3}):
 * {@code IDummyPart} core resolution from the world-biased offsets, orphan removal and
 * redstone forwarding; breaking a shell still destroys the core through
 * {@link #onRemove}, and port cells still resolve per-cell fluid/power masks through the
 * {@link DummyProxyEntity} subclass below.
 */
final class MachinePart extends BaseEntityBlock implements IDummyPart {
    private static final IntegerProperty X = IntegerProperty.create("dx", 0, 10);
    private static final IntegerProperty Z = IntegerProperty.create("dz", 0, 10);
    private static final IntegerProperty Y = IntegerProperty.create("dy", 0, 2);
    private static final BooleanProperty PORT = BooleanProperty.create("port");

    MachinePart() { super(MachineBlock.properties().noLootTable()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(X, Y, Z, PORT); }
    static BlockState state(BlockPos core, BlockPos pos, boolean port) {
        BlockPos d = pos.subtract(core);
        return Powergen2Registration.PART.get().defaultBlockState().setValue(X, d.getX() + 5).setValue(Z, d.getZ() + 5)
                .setValue(Y, d.getY()).setValue(PORT, port);
    }

    static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(5 - state.getValue(X), -state.getValue(Y), 5 - state.getValue(Z));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    /** One shell block serves every kind; the shared helper accepts any IMultiblock core. */
    @Override public Block coreBlock() { return null; }

    @Override public boolean isExtra(BlockState state) { return state.getValue(PORT); }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan shell removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, false) : 0;
    }

    @Override public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, true) : 0;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return state.getValue(PORT) ? new Proxy(pos, state) : null; }
    @Override public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(level.getBlockState(core(pos, state)).getBlock());
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        BlockState target = level.getBlockState(core);
        return target.getBlock() instanceof MachineBlock machine ? machine.use(target, level, core, player, hand, hit) : InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (state.is(next.getBlock())) return;
        BlockPos core = core(pos, state);
        if (!level.isClientSide && level.getBlockState(core).getBlock() instanceof MachineBlock) level.destroyBlock(core, true);
        super.onRemove(state, level, pos, next, moving);
    }

    static final class Proxy extends DummyProxyEntity {
        Proxy(BlockPos pos, BlockState state) { super(Powergen2Registration.PROXY.get(), pos, state); }
        private BlockEntity target(int mask) {
            BlockPos pos = core(worldPosition, getBlockState());
            if (level == null || !level.hasChunkAt(pos)) return null;
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof MachineBlock block && (block.kind.port(pos, state.getValue(MachineBlock.FACING), worldPosition) & mask) != 0)
                return level.getBlockEntity(pos);
            return null;
        }
        @Override public IEnergyHandler getEnergyHandler() { return target(2) instanceof IEnergyHandler handler ? handler : null; }
        @Override public IFluidUser getFluidCore() { return target(1) instanceof IFluidUser user ? user : null; }
    }
}
