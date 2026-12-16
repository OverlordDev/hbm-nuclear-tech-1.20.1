package com.hbm.port.machine.icf;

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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible shell of the ICF reactor, the 1.20 counterpart of the {@code BlockDummyable} dummy
 * metadata. Each part stores its relative core offset in the placement frame plus that frame's
 * facing, so the core resolves for every facing (the pre-{@code dummyable3} encoding applied
 * the local offsets on world axes and misresolved EAST/WEST vessels); the five port cells also
 * carry a {@link IcfPartEntity} that forwards the inventory and fluid contracts to the core.
 * Migrated to the shared dummyable layer in {@code dummyable3}: {@code IDummyPart} shells with
 * the original orphan removal and redstone forwarding, while {@link IcfStructureLayout}
 * keeps owning the multi-box union footprint.
 */
public class IcfPartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, IcfStructureLayout.HALF_WIDTH * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, IcfStructureLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 4);
    public static final BooleanProperty PORT = BooleanProperty.create("port");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public IcfPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 0).setValue(DY, 0).setValue(DZ, 0).setValue(PORT, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT, FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new IcfPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        Direction lateral = IcfStructureLayout.lateral(facing);
        int dx = state.getValue(DX) - IcfStructureLayout.HALF_WIDTH;
        int dz = state.getValue(DZ) - 2;
        return pos.offset(lateral.getStepX() * -dx + facing.getStepX() * -dz, -state.getValue(DY),
                lateral.getStepZ() * -dx + facing.getStepZ() * -dz);
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return IcfRegistration.ICF.get(); }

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

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof IcfReactorEntity reactor) {
            if (!level.isClientSide) player.openMenu(reactor);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            IcfStructureLayout.dismantle(level, core(pos, state), true, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
