package com.hbm.port.machine.workshop;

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
 * Port of {@code com.hbm.blocks.machine.MachineRotaryFurnace}: a dummyable multiblock with
 * dimensions {@code {4, 0, 1, 1, 2, 2}}, placement offset 1, hardness 5, blast resistance 10 and
 * the {@code brick_fire} texture. The 74 non-core cells are invisible
 * {@link RotaryFurnacePartBlock}s; the eight port cells carry a {@link RotaryFurnacePartEntity}
 * proxy, like the original {@code TileEntityProxyCombo().inventory().fluid()}.
 */
public class RotaryFurnaceBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public RotaryFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = RotaryFurnaceLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!RotaryFurnaceLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RotaryFurnaceEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? createTickerHelper(type, WorkshopRegistration.ROTARY_FURNACE_ENTITY.get(), RotaryFurnaceEntity::clientTick)
                : createTickerHelper(type, WorkshopRegistration.ROTARY_FURNACE_ENTITY.get(), RotaryFurnaceEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = RotaryFurnaceLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the rest of the original {@code fillSpace} 5 x 5 x 3 footprint around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        Set<BlockPos> ports = new HashSet<>(RotaryFurnaceLayout.portCells(core, facing));
        for (BlockPos pos : RotaryFurnaceLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = WorkshopRegistration.ROTARY_FURNACE_PART.get().defaultBlockState()
                    .setValue(RotaryFurnacePartBlock.DX, pos.getX() - core.getX() + 2)
                    .setValue(RotaryFurnacePartBlock.DY, pos.getY() - core.getY())
                    .setValue(RotaryFurnacePartBlock.DZ, pos.getZ() - core.getZ() + 2)
                    .setValue(RotaryFurnacePartBlock.PORT, ports.contains(pos));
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
        if (level.getBlockEntity(core) instanceof RotaryFurnaceEntity furnace && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, furnace, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every part and then the core; {@code knownCoreState} survives the 1.20 block swap. */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(WorkshopRegistration.ROTARY_FURNACE.get())) {
                for (BlockPos pos : RotaryFurnaceLayout.occupiedPositions(core, coreState.getValue(FACING))) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(WorkshopRegistration.ROTARY_FURNACE_PART.get())
                            && RotaryFurnacePartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(WorkshopRegistration.ROTARY_FURNACE.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof RotaryFurnaceEntity furnace) Containers.dropContents(level, core, furnace);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(WorkshopRegistration.ROTARY_FURNACE.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
