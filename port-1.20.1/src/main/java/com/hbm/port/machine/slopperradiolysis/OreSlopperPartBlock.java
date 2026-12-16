package com.hbm.port.machine.slopperradiolysis;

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
 * Invisible dummy of the ore slopper. The state stores the part offset from the core biased into
 * positive ranges, so the core can be resolved without knowing the facing. Because the long axis of
 * the machine follows the facing, both horizontal axes need the full {@code -3..3} range; the
 * perpendicular axis simply uses the middle three values. The eight original {@code makeExtra} cells
 * carry {@code PORT = true} and therefore a proxy entity, exactly like the original
 * {@code TileEntityProxyCombo().inventory().power().fluid()}.
 */
public class OreSlopperPartBlock extends BaseEntityBlock implements IDummyPart {
    public static final int XZ_OFFSET = OreSlopperLayout.LENGTH;
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, XZ_OFFSET * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, OreSlopperLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, XZ_OFFSET * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public OreSlopperPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, XZ_OFFSET).setValue(DY, 0)
                .setValue(DZ, XZ_OFFSET).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new OreSlopperPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(XZ_OFFSET - state.getValue(DX), -state.getValue(DY), XZ_OFFSET - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return SlopperRadiolysisRegistration.ORE_SLOPPER.get(); }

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

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(SlopperRadiolysisRegistration.ORE_SLOPPER.get())) {
            return InteractionResult.PASS;
        }
        return OreSlopperBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) OreSlopperBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
