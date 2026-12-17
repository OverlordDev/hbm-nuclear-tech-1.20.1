package com.hbm.port.machine.annihilator;

import java.util.HashSet;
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
 * Port of {@code com.hbm.blocks.machine.MachineAnnihilator}: material iron, hardness 5, resistance
 * 10, the {@code block_steel} texture and the two original boxes (the 3 x 3 x 9 main body plus the
 * 3 x 11 x 3 chimney three blocks behind the core).
 *
 * <p>Every shell cell is an invisible {@link AnnihilatorPartBlock}; the three original
 * {@code makeExtra} cells carry a {@link AnnihilatorPartEntity} that forwards the item and fluid
 * capabilities to the core. The original TESR ({@code annihilator.obj}) is not ported, so the core
 * renders the flat {@code block_steel} texture; see {@code merge/annihilator/NOTES.md}.</p>
 */
public class AnnihilatorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public AnnihilatorBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = AnnihilatorLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!AnnihilatorLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnnihilatorEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AnnihilatorRegistration.MACHINE_ANNIHILATOR_ENTITY.get(), AnnihilatorEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = AnnihilatorLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, state.getValue(FACING));
    }

    /** Fills both original {@code fillSpace} boxes and flags the three {@code makeExtra} cells. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        Set<BlockPos> ports = new HashSet<>(AnnihilatorLayout.portPositions(core, facing));
        for (BlockPos pos : AnnihilatorLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART.get().defaultBlockState()
                    .setValue(AnnihilatorPartBlock.DX, pos.getX() - core.getX() + AnnihilatorLayout.ALONG)
                    .setValue(AnnihilatorPartBlock.DY, pos.getY() - core.getY() + AnnihilatorLayout.EXTRA_DOWN)
                    .setValue(AnnihilatorPartBlock.DZ, pos.getZ() - core.getZ() + AnnihilatorLayout.ALONG)
                    .setValue(AnnihilatorPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the machine menu unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof AnnihilatorEntity annihilator && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, annihilator, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (!next.is(AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART.get())
                        && level.getBlockEntity(pos) instanceof AnnihilatorEntity annihilator) {
                    Containers.dropContents(level, pos, annihilator);
                }
                dismantle(level, pos, false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot and contents, while a broken core removes only its shells.
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            Direction facing = coreState.is(AnnihilatorRegistration.MACHINE_ANNIHILATOR.get())
                    ? coreState.getValue(FACING) : Direction.NORTH;

            if (coreState.is(AnnihilatorRegistration.MACHINE_ANNIHILATOR.get())) {
                for (BlockPos pos : AnnihilatorLayout.occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART.get())
                            && AnnihilatorPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(AnnihilatorRegistration.MACHINE_ANNIHILATOR.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof AnnihilatorEntity annihilator) Containers.dropContents(level, core, annihilator);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(AnnihilatorRegistration.MACHINE_ANNIHILATOR.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
