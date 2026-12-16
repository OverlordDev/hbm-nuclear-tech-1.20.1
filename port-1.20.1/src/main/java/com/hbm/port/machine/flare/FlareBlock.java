package com.hbm.port.machine.flare;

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
 * Port of {@code com.hbm.blocks.machine.MachineGasFlare}: a dummyable multiblock with dimensions
 * {@code {11, 0, 1, 1, 1, 1}}, placement offset 1, hardness 5, resistance 100 and the
 * {@code block_steel} texture. The core renders the steel cube; every other cell is an invisible
 * {@link FlarePartBlock}. The four {@code getAllPorts} cells (the core's horizontal neighbours on
 * the bottom layer) carry a {@link FlarePartEntity}, matching the original
 * {@code TileEntityProxyCombo(false, true, true)} upgrade.
 *
 * <p>The original look-overlay tooltip (burn/vent rates and fuel efficiency) is not ported
 * because the port has no look-overlay system yet; the values are documented on
 * {@link FlareEntity} and in {@code merge/flare/NOTES.md}.</p>
 */
public class FlareBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public FlareBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        BlockPos core = FlareLayout.coreFromAnchor(anchor, facing);
        if (!FlareLayout.canPlace(context.getLevel(), core, anchor)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlareEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        // No client-side flames or smoke are ported; only the server burns fluid.
        return level.isClientSide ? null : createTickerHelper(type, FlareRegistration.MACHINE_FLARE_ENTITY.get(), FlareEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = FlareLayout.coreFromAnchor(pos, facing);
        // The item was used on the front-middle cell; move the core there and fill the rest.
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : FlareLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = FlareRegistration.MACHINE_FLARE_PART.get().defaultBlockState()
                    .setValue(FlarePartBlock.DX, pos.getX() - core.getX() + FlareLayout.RADIUS)
                    .setValue(FlarePartBlock.DY, pos.getY() - core.getY())
                    .setValue(FlarePartBlock.DZ, pos.getZ() - core.getZ() + FlareLayout.RADIUS)
                    .setValue(FlarePartBlock.PORT, FlareLayout.isPort(core, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the flare GUI from the core or any shell cell. */
    public static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof FlareEntity flare && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, flare, core);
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
     * Removes every shell cell and, when {@code destroyCore} is set, also the core with its loot
     * and inventory contents. {@code knownCoreState} is the state passed to {@code onRemove}: 1.20
     * has already replaced the core block by the time that hook runs, so reading it back would see
     * air and skip the shells.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.getBlock() instanceof FlareBlock) {
                for (BlockPos pos : FlareLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(FlareRegistration.MACHINE_FLARE_PART.get())
                            && FlarePartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (coreState.is(FlareRegistration.MACHINE_FLARE.get())) {
                if (destroyCore) {
                    if (level.getBlockEntity(core) instanceof FlareEntity flare) {
                        Containers.dropContents(level, core, flare);
                    }
                    level.destroyBlock(core, true);
                } else if (level.getBlockState(core).is(FlareRegistration.MACHINE_FLARE.get())) {
                    level.removeBlock(core, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
