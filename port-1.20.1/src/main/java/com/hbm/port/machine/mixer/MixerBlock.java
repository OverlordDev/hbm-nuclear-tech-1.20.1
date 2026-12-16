package com.hbm.port.machine.mixer;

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
 * Port of {@code com.hbm.blocks.machine.MachineMixer}: a dummyable multiblock with dimensions
 * {@code {2, 0, 0, 0, 0, 0}}, placement offset 0, hardness 5, resistance 30 and the
 * {@code block_steel} texture. The clicked block is the core and the two shells above it are
 * invisible; only the top shell is a port cell and therefore carries a {@link MixerPartEntity}.
 *
 * <p>The original stores the placement rotation in the dummy metadata; because the column has no
 * horizontal extent the geometry is rotation-invariant, so the port keeps a {@code FACING} value
 * for parity with the other machines and uses it for nothing else.</p>
 */
public class MixerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public MixerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = MixerLayout.coreFromAnchor(context.getClickedPos());
        if (!MixerLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MixerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return createTickerHelper(type, MixerRegistration.MACHINE_MIXER_ENTITY.get(), MixerEntity::clientTick);
        return createTickerHelper(type, MixerRegistration.MACHINE_MIXER_ENTITY.get(), MixerEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        createParts(level, pos);
    }

    /** Fills the two shells of the 1 x 3 x 1 footprint above the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : MixerLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dy = pos.getY() - core.getY();
            BlockState part = MixerRegistration.MACHINE_MIXER_PART.get().defaultBlockState()
                    .setValue(MixerPartBlock.DY, dy - 1)
                    .setValue(MixerPartBlock.PORT, MixerLayout.isPortOffset(dy));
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
        if (level.getBlockEntity(core) instanceof MixerEntity mixer && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, mixer, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot and contents, while a broken core removes only its shells.
     * {@code knownCoreState} carries the state because 1.20 replaces the block before
     * {@code onRemove} runs.
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(MixerRegistration.MACHINE_MIXER.get())) {
                for (BlockPos pos : MixerLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(MixerRegistration.MACHINE_MIXER_PART.get())
                            && MixerPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(MixerRegistration.MACHINE_MIXER.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof MixerEntity mixer) Containers.dropContents(level, core, mixer);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(MixerRegistration.MACHINE_MIXER.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
