package com.hbm.port.machine.excavator;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineExcavator}: a {@code BlockDummyable} with dimensions
 * {@code {3, 0, 3, 3, 3, 3}}, offset 3, height offset 3, hardness 5 and resistance 100, textured
 * {@code block_steel}. The clicked cell is moved into the core position three blocks behind and
 * three blocks above, then the 261 remaining cells of {@link ExcavatorLayout} become invisible
 * shells. Only the four port cells carry a block entity.
 *
 * <p>The original has no TESR on the block itself (the drill model is a separate tile renderer),
 * so every cell renders nothing in 1.7.10; the port renders the core as the original steel cube and
 * keeps the shells invisible. See {@code merge/excavator/NOTES.md} for the omitted renderer.</p>
 */
public class ExcavatorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public ExcavatorBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = ExcavatorLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!ExcavatorLayout.canPlace(context.getLevel(), core, facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExcavatorEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        // The original ticks the drill logic on the server and the drill/crusher animations on the
        // client; both are kept, only the TESR that would display them is not ported.
        return createTickerHelper(type, ExcavatorRegistration.MACHINE_EXCAVATOR_ENTITY.get(), ExcavatorEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = ExcavatorLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** {@code fillSpace} plus the four {@code makeExtra} upgrades, in one pass. */
    public static void createParts(Level level, BlockPos core, Direction facing) {
        List<BlockPos> ports = ExcavatorLayout.portPositions(core, facing);
        for (BlockPos pos : ExcavatorLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = ExcavatorRegistration.MACHINE_EXCAVATOR_PART.get().defaultBlockState()
                    .setValue(ExcavatorPartBlock.DX, pos.getX() - core.getX() + ExcavatorLayout.RADIUS)
                    .setValue(ExcavatorPartBlock.DY, pos.getY() - core.getY() + ExcavatorLayout.BELOW)
                    .setValue(ExcavatorPartBlock.DZ, pos.getZ() - core.getZ() + ExcavatorLayout.RADIUS)
                    .setValue(ExcavatorPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the original GUI unless the player is sneaking. */
    public static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof ExcavatorEntity excavator && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, excavator, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        dismantle(level, core, destroyCore, null);
    }

    /**
     * Removes every shell and then the core. {@code knownCoreState} is required when called from
     * {@code onRemove} because 1.20 has already replaced the core block by then. The guard mirrors
     * {@code BlockDummyable.safeRem} and keeps the nested removals from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.getBlock() instanceof ExcavatorBlock) {
                Direction facing = coreState.getValue(FACING);
                for (BlockPos pos : ExcavatorLayout.occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(ExcavatorRegistration.MACHINE_EXCAVATOR_PART.get())
                            && ExcavatorPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (coreState.is(ExcavatorRegistration.MACHINE_EXCAVATOR.get())) {
                if (destroyCore) {
                    if (level.getBlockEntity(core) instanceof ExcavatorEntity excavator) {
                        Containers.dropContents(level, core, excavator);
                    }
                    level.destroyBlock(core, true);
                } else if (level.getBlockState(core).is(ExcavatorRegistration.MACHINE_EXCAVATOR.get())) {
                    level.removeBlock(core, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
