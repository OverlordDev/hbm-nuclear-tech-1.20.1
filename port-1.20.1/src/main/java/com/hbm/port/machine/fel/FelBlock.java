package com.hbm.port.machine.fel;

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
import com.hbm.port.machine.silex.SilexRegistration;

/**
 * Port of {@code com.hbm.blocks.machine.MachineFEL}: dimensions {@code {2, 0, 4, 2, 1, 1}},
 * placement offset 2, hardness 5 and resistance 10. The original has no model of its own beyond the
 * {@code block_steel} texture, so the core renders as that cube and the 62 dummies are invisible;
 * only the energy port cell at the back carries a block entity, exactly like the original
 * {@code TileEntityProxyEnergy} dummies.
 */
public class FelBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public FelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = FelLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!FelLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FelEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, SilexRegistration.MACHINE_FEL_ENTITY.get(), FelEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = FelLayout.coreFromAnchor(pos, facing);
        // The item was used on the front section; move the core block there and fill the dummies.
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        Direction lateral = facing.getClockWise();
        for (int y = 0; y <= FelLayout.HEIGHT; y++) {
            for (int depth = -FelLayout.BACK; depth <= FelLayout.FRONT; depth++) {
                for (int side = -FelLayout.SIDE; side <= FelLayout.SIDE; side++) {
                    BlockPos pos = core.relative(facing, depth).relative(lateral, side).above(y);
                    if (pos.equals(core)) continue;
                    BlockState part = SilexRegistration.MACHINE_FEL_PART.get().defaultBlockState()
                            .setValue(FelPartBlock.FACING, facing)
                            .setValue(FelPartBlock.DEPTH, depth + FelLayout.BACK)
                            .setValue(FelPartBlock.SIDE, side + FelLayout.SIDE)
                            .setValue(FelPartBlock.DY, y)
                            .setValue(FelPartBlock.PORT, depth == -FelLayout.BACK && y == 1 && side == 0);
                    level.setBlock(pos, part, 3);
                }
            }
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FelEntity fel) player.openMenu(fel);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof FelEntity fel) Containers.dropContents(level, pos, fel);
                dismantle(level, pos, state.getValue(FACING), false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes the 62 dummies of the core; the guard keeps the nested core removal from recursing. */
    public static void dismantle(Level level, BlockPos core, Direction facing, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(SilexRegistration.MACHINE_FEL.get())) level.destroyBlock(core, true);
            for (BlockPos pos : FelLayout.occupiedPositions(core, facing)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState partState = level.getBlockState(pos);
                if (partState.is(SilexRegistration.MACHINE_FEL_PART.get()) && FelPartBlock.core(pos, partState).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
