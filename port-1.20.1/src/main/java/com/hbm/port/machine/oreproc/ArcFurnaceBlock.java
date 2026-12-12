package com.hbm.port.machine.oreproc;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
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
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineArcFurnaceLarge}: a dummyable multiblock with the
 * main dimensions {@code {4, 0, 2, 2, 2, 2}}, the rear annex {@code {4, 0, 3, -2, 1, 1}},
 * placement offset 2, hardness 5, resistance 10 and the {@code block_steel} texture. Right-clicking
 * with a shovel drains the internal molten bath into {@code scraps}, exactly like the original.
 */
public class ArcFurnaceBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public ArcFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = ArcFurnaceLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!ArcFurnaceLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcFurnaceEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, OreProcRegistration.MACHINE_ARC_FURNACE_ENTITY.get(), ArcFurnaceEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = ArcFurnaceLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, state.getValue(FACING));
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : ArcFurnaceLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = OreProcRegistration.MACHINE_ARC_FURNACE_PART.get().defaultBlockState()
                    .setValue(ArcFurnacePartBlock.DX, pos.getX() - core.getX() + 3)
                    .setValue(ArcFurnacePartBlock.DY, pos.getY() - core.getY())
                    .setValue(ArcFurnacePartBlock.DZ, pos.getZ() - core.getZ() + 3);
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = pos;
        if (!(level.getBlockEntity(core) instanceof ArcFurnaceEntity furnace)) return InteractionResult.PASS;

        if (!player.isShiftKeyDown() && player.getItemInHand(hand).is(ItemTags.SHOVELS)) {
            for (com.hbm.port.machine.foundry.MoltenStack liquid : furnace.liquids) {
                ItemStack scrap = com.hbm.port.machine.foundry.ItemScraps.create(liquid);
                if (!player.getInventory().add(scrap)) {
                    ItemEntity item = new ItemEntity(level, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, scrap);
                    level.addFreshEntity(item);
                }
            }
            furnace.clearLiquids();
            player.getInventory().setChanged();
            return InteractionResult.CONSUME;
        }

        return openMenu(level, core, player);
    }

    /** {@code standardOpenBehavior}: opens the machine menu unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof ArcFurnaceEntity furnace && player instanceof ServerPlayer serverPlayer) {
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

    /** Removes every part and then the core; a broken shell destroys the core with its contents. */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(OreProcRegistration.MACHINE_ARC_FURNACE.get())) {
                Direction facing = coreState.getValue(FACING);
                for (BlockPos pos : ArcFurnaceLayout.occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(OreProcRegistration.MACHINE_ARC_FURNACE_PART.get())
                            && ArcFurnacePartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(OreProcRegistration.MACHINE_ARC_FURNACE.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof ArcFurnaceEntity furnace) Containers.dropContents(level, core, furnace);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(OreProcRegistration.MACHINE_ARC_FURNACE.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
