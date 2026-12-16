package com.hbm.port.machine.industrial;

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
 * Invisible shell of the industrial boiler; 44 of them fill the 3 x 5 x 3 volume around the core.
 *
 * <p>The state stores the part's offset from the core (DX/DZ biased by 1, DY the vertical offset),
 * so the core can be found without knowing the facing. Only the five original port positions carry
 * a block entity ({@code PORT = true}), which is the counterpart of the original
 * {@code TileEntityProxyCombo().fluid()} made by {@code makeExtra}. The other shells have no block
 * entity, so a duct cannot subscribe through them, exactly like the original.</p>
 */
public class IndustrialBoilerPartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, IndustrialBoilerLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, IndustrialBoilerLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, IndustrialBoilerLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public IndustrialBoilerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 0).setValue(DZ, 1).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new IndustrialBoilerPortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(IndustrialBoilerLayout.RADIUS - state.getValue(DX), -state.getValue(DY),
                IndustrialBoilerLayout.RADIUS - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER; }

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
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(core) instanceof IndustrialBoilerEntity boiler)) return InteractionResult.PASS;
        return IndustrialBoilerBlock.useBoiler(level, player, hand, boiler);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) IndustrialBoilerBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
