package com.hbm.port.machine.turbinereformer;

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
 * Invisible shell of the large steam turbine; 29 of them fill the 5 x 3 x 2 volume around the
 * core. The state stores the part offset from the core (DX/DZ biased by the original asymmetry),
 * so the core can be found without knowing the facing. Only the three tile port cells carry a
 * block entity ({@code PORT = true}), the counterpart of the original {@code makeExtra} proxies
 * that actually received a UNINOS node.
 */
public class LargeTurbinePartBlock extends BaseEntityBlock implements IDummyPart {
    // World-axis offsets biased by DEPTH_BACK (3) on both axes: with an EAST/WEST facing the
    // five-block depth axis lies along X, so a per-axis bias crashes placement (dummyable2).
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, LargeTurbineLayout.DEPTH_BACK * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, LargeTurbineLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, LargeTurbineLayout.DEPTH_BACK * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public LargeTurbinePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, LargeTurbineLayout.DEPTH_BACK)
                .setValue(DY, 0).setValue(DZ, LargeTurbineLayout.DEPTH_BACK).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new LargeTurbinePartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(LargeTurbineLayout.DEPTH_BACK - state.getValue(DX), -state.getValue(DY),
                LargeTurbineLayout.DEPTH_BACK - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get(); }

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
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get())) return InteractionResult.PASS;
        return LargeTurbineBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) LargeTurbineBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
