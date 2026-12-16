package com.hbm.port.machine.utilmachines;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import com.hbm.port.api.persist.IPersistentNBT;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Shared core block of the ported {@code BlockDummyable} machines: placement check, core relocation
 * behind the clicked cell, shell filling, menu opening and dismantling.
 *
 * <p>The facing is kept as a block state even for the rotation-symmetric machines because the
 * original {@code onBlockPlacedBy} derives the core position from the player's rotation; all four
 * variants render the same model.</p>
 */
public abstract class UtilMachineBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected UtilMachineBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** The original {@code getDimensions()} footprint as a cell set. */
    public abstract UtilMachineShape shape();

    protected abstract Block partBlock();

    /** Builds the port part block entity for one cell, or {@code null} when it has none. */
    protected abstract void createParts(Level level, BlockPos core, Direction facing);

    /** Whether right-clicking the machine opens a menu. */
    protected boolean hasMenu() { return true; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = this.shape().coreFromAnchor(context.getClickedPos(), facing);
        if (!this.shape().canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return createCore(pos, state);
    }

    @Nullable protected abstract BlockEntity createCore(BlockPos pos, BlockState state);

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = this.shape().coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        createParts(level, core, facing);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!this.hasMenu()) return InteractionResult.PASS;
        return UtilMachinesMultiblock.openMenu(level, pos, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                UtilMachinesMultiblock.dismantle(level, pos, false, state, this.shape(), this, this.partBlock());
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
