package com.hbm.port.machine.pyrocoker;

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
 * Invisible dummy of the pyro oven. The state stores the part offset from the core (biased by the
 * layout radii on X/Z, vertical offset uncompressed), so the core can be resolved without knowing
 * the facing. Only the six {@code makeExtra} port cells ({@code PORT = true}) have a block entity,
 * like the original {@code TileEntityProxyCombo(...).inventory().power().fluid()}.
 */
public class PyroOvenPartBlock extends BaseEntityBlock implements IDummyPart {
    // Both axes biased by RADIUS_Z (3): an EAST/WEST facing transposes the 5 x 7 footprint,
    // so the world X offset ranges over the Z radius too (dummyable2 rotation fix).
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, PyroOvenLayout.RADIUS_Z * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, PyroOvenLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, PyroOvenLayout.RADIUS_Z * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public PyroOvenPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(DX, PyroOvenLayout.RADIUS_Z)
                .setValue(DY, 0)
                .setValue(DZ, PyroOvenLayout.RADIUS_Z)
                .setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new PyroOvenPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(PyroOvenLayout.RADIUS_Z - state.getValue(DX), -state.getValue(DY),
                PyroOvenLayout.RADIUS_Z - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return PyroCokerRegistration.MACHINE_PYROOVEN.get(); }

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
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(PyroCokerRegistration.MACHINE_PYROOVEN.get())) return InteractionResult.PASS;
        return PyroOvenBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) PyroOvenBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
