package com.hbm.port.machine.chemfactory;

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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible dummy of the chemical factory. The state stores the part offset from the core (biased by
 * two on X/Z, vertical offset uncompressed), so the core can be resolved without knowing the
 * facing. Only the twenty six port cells have {@code PORT = true} and therefore a block entity,
 * like the original {@code makeExtra} upgraded those cells to {@code TileEntityProxyDyn}.
 */
public class ChemFactoryPartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 4);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 2);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 4);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public ChemFactoryPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 2).setValue(DY, 0).setValue(DZ, 2).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new ChemFactoryPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(2 - state.getValue(DX), -state.getValue(DY), 2 - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return ChemFactoryRegistration.machineChemicalFactory(); }

    @Override public boolean isExtra(BlockState state) { return state.getValue(PORT); }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan shell removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    @Override public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, false) : 0;
    }

    @Override public int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, true) : 0;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(ChemFactoryRegistration.machineChemicalFactory())) return InteractionResult.PASS;
        return ChemFactoryBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) ChemFactoryBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
