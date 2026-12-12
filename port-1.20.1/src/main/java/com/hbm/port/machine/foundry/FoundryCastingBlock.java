package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.machine.FoundryCastingBase}. Both casting blocks keep the original
 * right-click order: take the cast item, insert a matching mold, or shovel out the molten material.
 */
public abstract class FoundryCastingBlock extends BaseEntityBlock implements FoundryAcceptor {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected FoundryCastingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public abstract VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context);

    public static VoxelShape box(double height) { return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, height, 1.0D); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, entity) -> {
            if (entity instanceof FoundryCastingEntity casting) casting.tickServer();
        };
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FoundryCastingEntity casting)) return InteractionResult.PASS;

        if (!casting.getItem(1).isEmpty()) {
            ItemStack out = casting.getItem(1).copy();
            if (!player.getInventory().add(out)) player.drop(out, false);
            casting.setItem(1, ItemStack.EMPTY);
            return InteractionResult.SUCCESS;
        }

        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ItemMold && casting.getItem(0).isEmpty()) {
            ItemMold.Mold mold = ItemMold.getMold(held);
            if (mold.size == casting.getMoldSize()) {
                ItemStack installed = held.copyWithCount(1);
                casting.setItem(0, installed);
                held.shrink(1);
                return InteractionResult.SUCCESS;
            }
        }

        if (held.is(net.minecraft.tags.ItemTags.SHOVELS) && casting.amount > 0) {
            ItemStack scrap = ItemScraps.create(new MoltenStack(casting.type, casting.amount));
            if (!player.getInventory().add(scrap)) player.drop(scrap, false);
            casting.amount = 0;
            casting.type = null;
            casting.setChanged();
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.SUCCESS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof FoundryCastingEntity casting) {
            if (casting.amount > 0 && casting.type != null) {
                Block.popResource(level, pos, ItemScraps.create(new MoltenStack(casting.type, casting.amount)));
                casting.amount = 0;
            }
            Containers.dropContents(level, pos, casting);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /// ACCEPTOR ///
    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryAcceptor acceptor
                && acceptor.canAcceptPartialPour(level, pos, hitX, hitY, hitZ, side, stack);
    }
    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryAcceptor acceptor
                ? acceptor.pour(level, pos, hitX, hitY, hitZ, side, stack) : stack;
    }
    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryAcceptor acceptor && acceptor.canAcceptPartialFlow(level, pos, side, stack);
    }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryAcceptor acceptor ? acceptor.flow(level, pos, side, stack) : stack;
    }
}
