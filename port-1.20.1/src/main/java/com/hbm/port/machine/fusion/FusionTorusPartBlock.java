package com.hbm.port.machine.fusion;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.multiblock.MultiblockHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Visible shell of the fusion vessel, the 1.20 counterpart of the {@code BlockDummyable} dummy
 * metadata. Every part stores its layout offset, so the controller can be found from any cell
 * without a block entity. The {@code variant} property selects the original component texture,
 * which is how the original {@code RenderFusionTorusMultiblock} drew the vessel (a grid of small
 * component blocks), so the assembled torus keeps its intended appearance without a TESR.
 *
 * <p>Only the 25 non-core port cells carry a {@link FusionTorusPortEntity}; the other cells have
 * no block entity and cannot be used as a connection, exactly like the original dummy blocks
 * below metadata 6.</p>
 *
 * <p>Migrated to the shared dummyable layer in {@code dummyable3} while staying visible: the
 * block implements {@code IDummyPart} (core from the stored layout offset, {@code PORT} cells
 * are the original {@code makeExtra} cells) and gained the original orphan removal and
 * redstone forwarding; dismantling stays with {@link FusionTorusBlock} because the footprint
 * is the sparse {@link FusionLayout}, not the full bounding box.</p>
 */
public class FusionTorusPartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, FusionLayout.SIZE - 1);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, FusionLayout.HEIGHT - 1);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, FusionLayout.SIZE - 1);
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public FusionTorusPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(DX, FusionLayout.CORE_X)
                .setValue(DY, 0)
                .setValue(DZ, FusionLayout.CORE_Z)
                .setValue(VARIANT, 0)
                .setValue(PORT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, VARIANT, PORT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new FusionTorusPortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(FusionLayout.RADIUS - state.getValue(DX), -state.getValue(DY),
                FusionLayout.RADIUS - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return FusionRegistration.FUSION_TORUS.get(); }

    @Override public boolean isExtra(BlockState state) { return state.getValue(PORT); }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan vessel cell removes itself. */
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
        if (level.getBlockEntity(core) instanceof FusionTorusEntity torus) {
            if (!level.isClientSide) player.openMenu(torus);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) FusionTorusBlock.partRemoved(level, core(pos, state));
        super.onRemove(state, level, pos, next, moving);
    }

    /** Parts never drop: the original dummy blocks drop nothing and the core drops the item. */
    @Override
    public java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return java.util.Collections.emptyList();
    }
}
