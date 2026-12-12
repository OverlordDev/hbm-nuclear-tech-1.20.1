package com.hbm.port.machine.foundry;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
 * Port of {@code com.hbm.blocks.machine.MachineCrucible}. The original dummyable core is replaced
 * by this core block plus {@link CruciblePartBlock}; the footprint is the original
 * {@code getDimensions()} of 3 x 3 x 2 blocks with the core in the middle of the bottom layer.
 */
public class CrucibleBlock extends BaseEntityBlock implements FoundryAcceptor {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public CrucibleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CrucibleEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FoundryRegistration.CRUCIBLE_ENTITY, CrucibleEntity::serverTick);
    }

    public static void place(Level level, BlockPos core, Direction facing) {
        level.setBlock(core, FoundryRegistration.MACHINE_CRUCIBLE.defaultBlockState().setValue(FACING, facing), 3);
        for (BlockPos pos : CrucibleLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = FoundryRegistration.MACHINE_CRUCIBLE_PART.defaultBlockState()
                    .setValue(CruciblePartBlock.DX, pos.getX() - core.getX() + 1)
                    .setValue(CruciblePartBlock.DY, pos.getY() - core.getY())
                    .setValue(CruciblePartBlock.DZ, pos.getZ() - core.getZ() + 1);
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return useCore(level, pos, player, hand);
    }

    public static InteractionResult useCore(Level level, BlockPos core, Player player, InteractionHand hand) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(core) instanceof CrucibleEntity crucible)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (held.is(net.minecraft.tags.ItemTags.SHOVELS)) {
            List<MoltenStack> stacks = new java.util.ArrayList<>();
            stacks.addAll(crucible.recipeStack);
            stacks.addAll(crucible.wasteStack);
            for (MoltenStack stack : stacks) {
                ItemStack scrap = ItemScraps.create(new MoltenStack(stack.material, stack.amount));
                if (!player.getInventory().add(scrap)) player.drop(scrap, false);
            }
            crucible.recipeStack.clear();
            crucible.wasteStack.clear();
            crucible.setChanged();
            return InteractionResult.SUCCESS;
        }
        player.openMenu(crucible);
        return InteractionResult.CONSUME;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) place(level, pos, state.getValue(FACING));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof CrucibleEntity crucible) {
                dropMolten(level, pos, crucible);
                Containers.dropContents(level, pos, crucible);
            }
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static void dropMolten(Level level, BlockPos pos, CrucibleEntity crucible) {
        for (MoltenStack stack : crucible.recipeStack) {
            Block.popResource(level, pos, ItemScraps.create(new MoltenStack(stack.material, stack.amount)));
        }
        for (MoltenStack stack : crucible.wasteStack) {
            Block.popResource(level, pos, ItemScraps.create(new MoltenStack(stack.material, stack.amount)));
        }
        crucible.recipeStack.clear();
        crucible.wasteStack.clear();
    }

    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(FoundryRegistration.MACHINE_CRUCIBLE)) level.destroyBlock(core, true);
            for (BlockPos pos : CrucibleLayout.occupiedPositions(core)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(FoundryRegistration.MACHINE_CRUCIBLE_PART) && CruciblePartBlock.core(pos, state).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /// CRUCIBLE ACCEPTOR (core) ///
    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof CrucibleEntity crucible
                && crucible.canAcceptPartialPour(level, pos, hitX, hitY, hitZ, side, stack);
    }
    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof CrucibleEntity crucible
                ? crucible.pour(level, pos, hitX, hitY, hitZ, side, stack) : stack;
    }
    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return false; }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return null; }
}
