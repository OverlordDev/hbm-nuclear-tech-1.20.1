package com.hbm.port.machine.silex;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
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
 * Port of {@code com.hbm.blocks.machine.MachineSILEX}: dimensions {@code {2, 0, 1, 1, 1, 1}},
 * placement offset 1, hardness 5 and resistance 10, rendered as the {@code block_steel} core cube
 * with 26 invisible dummies. Every dummy carries a fluid proxy, exactly like the original
 * {@code TileEntityProxyCombo(true, false, true)}.
 */
public class SilexBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public SilexBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = SilexLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!SilexLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SilexEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, SilexRegistration.MACHINE_SILEX_ENTITY.get(), SilexEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = SilexLayout.coreFromAnchor(pos, facing);
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (int y = 0; y <= SilexLayout.HEIGHT; y++) {
            for (int depth = -1; depth <= 1; depth++) {
                for (int side = -1; side <= 1; side++) {
                    BlockPos pos = core.relative(facing, depth).relative(SilexLayout.lateral(facing), side).above(y);
                    if (pos.equals(core)) continue;
                    BlockState part = SilexRegistration.MACHINE_SILEX_PART.get().defaultBlockState()
                            .setValue(SilexPartBlock.DX, pos.getX() - core.getX() + 1)
                            .setValue(SilexPartBlock.DY, y)
                            .setValue(SilexPartBlock.DZ, pos.getZ() - core.getZ() + 1);
                    level.setBlock(pos, part, 3);
                }
            }
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SilexEntity silex) player.openMenu(silex);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof SilexEntity silex) Containers.dropContents(level, pos, silex);
                dismantle(level, pos, state.getValue(FACING), false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * {@code MachineSILEX.breakBlock} as called by the FEL: the machine inventory drops, the block
     * itself drops exactly one {@code machine_silex} item and every dummy is removed.
     */
    public static void breakFromBeam(Level level, SilexEntity silex) {
        BlockPos core = silex.getBlockPos();
        Direction facing = silex.getFacing();
        Containers.dropContents(level, core, silex);
        level.removeBlock(core, false);
        level.addFreshEntity(new ItemEntity(level, core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D,
                new ItemStack(SilexRegistration.MACHINE_SILEX_ITEM.get())));
        dismantle(level, core, facing, false);
    }

    /** Removes the 26 dummies of the core; the guard keeps the nested core removal from recursing. */
    public static void dismantle(Level level, BlockPos core, Direction facing, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(SilexRegistration.MACHINE_SILEX.get())) level.destroyBlock(core, true);
            for (BlockPos pos : SilexLayout.occupiedPositions(core, facing)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState partState = level.getBlockState(pos);
                if (partState.is(SilexRegistration.MACHINE_SILEX_PART.get()) && SilexPartBlock.core(pos, partState).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /**
     * The same removal without the facing: the 3 x 3 x 3 volume is symmetric, so a box scan finds
     * every part by its stored core offset. Used when the core block is already gone.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(SilexRegistration.MACHINE_SILEX.get())) level.destroyBlock(core, true);
            for (int dy = 0; dy <= SilexLayout.HEIGHT; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(SilexRegistration.MACHINE_SILEX_PART.get()) && SilexPartBlock.core(pos, partState).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
