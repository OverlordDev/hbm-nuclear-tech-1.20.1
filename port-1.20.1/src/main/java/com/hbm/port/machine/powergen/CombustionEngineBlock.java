package com.hbm.port.machine.powergen;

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
 * Port of {@code com.hbm.blocks.machine.MachineCombustionEngine}: a dummyable multiblock with
 * dimensions {@code {1, 0, 1, 0, 3, 2}}, placement offset 0, {@code Material.iron}, hardness 5,
 * resistance 10 and the {@code block_steel} texture.
 *
 * <p>The core renders the steel cube; the other 23 cells are invisible
 * {@link CombustionEnginePartBlock}s. The four {@code getAllPorts} cells carry a
 * {@link CombustionEnginePartEntity}, matching the original {@code makeExtra} upgrade
 * ({@code TileEntityProxyCombo().power().fluid()}). Right-clicking opens the GUI like
 * {@code standardOpenBehavior(world, x, y, z, player, 0)}.</p>
 */
public class CombustionEngineBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public CombustionEngineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = CombustionEngineLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!CombustionEngineLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CombustionEngineEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_ENTITY.get(), CombustionEngineEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = CombustionEngineLayout.coreFromAnchor(pos, facing);
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : CombustionEngineLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_PART.get().defaultBlockState()
                    .setValue(CombustionEnginePartBlock.DX, pos.getX() - core.getX() + CombustionEngineLayout.BIAS)
                    .setValue(CombustionEnginePartBlock.DY, pos.getY() - core.getY())
                    .setValue(CombustionEnginePartBlock.DZ, pos.getZ() - core.getZ() + CombustionEngineLayout.BIAS)
                    .setValue(CombustionEnginePartBlock.PORT, CombustionEngineLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the engine GUI from the core or any shell cell. */
    public static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof CombustionEngineEntity engine && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, engine, core);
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

    /** Removes every shell cell and, when asked, the core with its loot and inventory contents. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.getBlock() instanceof CombustionEngineBlock) {
                for (int dx = -CombustionEngineLayout.BIAS; dx <= CombustionEngineLayout.BIAS; dx++) {
                    for (int dy = 0; dy <= CombustionEngineLayout.HEIGHT; dy++) {
                        for (int dz = -CombustionEngineLayout.BIAS; dz <= CombustionEngineLayout.BIAS; dz++) {
                            BlockPos pos = core.offset(dx, dy, dz);
                            if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                            BlockState partState = level.getBlockState(pos);
                            if (partState.is(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_PART.get())
                                    && CombustionEnginePartBlock.core(pos, partState).equals(core)) {
                                level.removeBlock(pos, false);
                            }
                        }
                    }
                }
            }
            if (coreState.is(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get())) {
                if (destroyCore) {
                    if (level.getBlockEntity(core) instanceof CombustionEngineEntity engine) {
                        Containers.dropContents(level, core, engine);
                    }
                    level.destroyBlock(core, true);
                } else if (level.getBlockState(core).is(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get())) {
                    level.removeBlock(core, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
