package com.hbm.port.machine.turbine;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.multiblock.MultiblockHelper;
import net.minecraft.core.Direction;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Invisible shell of the industrial steam turbine; 62 of them fill the 7 x 3 x 3 volume around the
 * core. The state stores the part's world offset from the core (DX/DZ biased by 3, DY the vertical
 * offset), so the core can be found without knowing the facing direction. Only the seven original
 * {@code getAllPorts} cells carry a block entity ({@code PORT = true}), the counterpart of the
 * original {@code TileEntityProxyCombo().fluid().power()} created by {@code makeExtra}; every
 * other shell has no block entity and therefore cannot be used as a port.
 */
public class IndustrialTurbinePartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, TurbineLayout.DEPTH * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, TurbineLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, TurbineLayout.DEPTH * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public IndustrialTurbinePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, TurbineLayout.DEPTH)
                .setValue(DY, 0).setValue(DZ, TurbineLayout.DEPTH).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new IndustrialTurbinePortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(TurbineLayout.DEPTH - state.getValue(DX), -state.getValue(DY), TurbineLayout.DEPTH - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get(); }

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

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) IndustrialTurbineBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
