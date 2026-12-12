package com.hbm.port.machine.gascent;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineGasCent}: one registered block with a 1 x 4 column
 * of invisible parts, dimensions {@code {3, 0, 0, 0, 0, 0}}, offset 0, hardness 5, resistance 10
 * and the original {@code block_steel} texture.
 *
 * <p>The original has no TESR and no model of its own, only the block texture and the two
 * highlight boxes (the full base block and the 0.875-wide tower up to y+4). The core therefore
 * renders as the steel cube and the three parts are invisible, like the other ported
 * multiblocks.</p>
 */
public class GasCentBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public GasCentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!GasCentLayout.canPlace(context.getLevel(), context.getClickedPos())) return null;
        // Original: meta = player look direction + BlockDummyable.offset (10).
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasCentEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, GasCentRegistration.MACHINE_GAS_CENT_ENTITY.get(), GasCentEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) createParts(level, pos);
    }

    public static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : GasCentLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = GasCentRegistration.MACHINE_GAS_CENT_PART.get().defaultBlockState()
                    .setValue(GasCentPartBlock.DY, pos.getY() - core.getY());
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GasCentEntity gasCent) player.openMenu(gasCent);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof GasCentEntity gasCent) Containers.dropContents(level, pos, gasCent);
                dismantle(level, pos, false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes the three parts of the column; the guard keeps the nested core removal from recursing. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(GasCentRegistration.MACHINE_GAS_CENT.get())) level.destroyBlock(core, true);
            for (BlockPos pos : GasCentLayout.occupiedPositions(core)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(GasCentRegistration.MACHINE_GAS_CENT_PART.get()) && GasCentPartBlock.core(pos, state).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
