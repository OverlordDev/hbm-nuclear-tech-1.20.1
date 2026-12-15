package com.hbm.port.block.radio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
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

/** Port of {@code com.hbm.blocks.network.RadioAUTOCAL} and its dummy block (dimensions {1,0,0,0,0,0}). */
public class RadioAutocalBlock extends Block implements EntityBlock {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    RadioAutocalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        if (context.getLevel().isOutsideBuildHeight(pos.above())
                || !context.getLevel().getBlockState(pos.above()).canBeReplaced()) return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) level.setBlock(pos.above(), RadioRegistration.AUTOCAL_PART.get().defaultBlockState(), 3);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioAutocalEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != RadioRegistration.AUTOCAL_ENTITY.get() ? null
                : (l, p, s, t) -> ((RadioAutocalEntity) t).tick();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof RadioAutocalEntity autocal && player instanceof ServerPlayer server) {
            NetworkHooks.openScreen(server, autocal, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockPos other = pos.above();
            if (level.getBlockState(other).is(RadioRegistration.AUTOCAL_PART.get())) level.removeBlock(other, false);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** Invisible dummy above the core; no block entity, no drops of its own, full cube collision. */
    public static final class Part extends Block {
        Part(Properties properties) {
            super(properties);
        }

        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (player.isShiftKeyDown()) return InteractionResult.PASS;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            BlockPos core = pos.below();
            if (level.getBlockState(core).is(RadioRegistration.AUTOCAL.get())
                    && level.getBlockEntity(core) instanceof RadioAutocalEntity autocal && player instanceof ServerPlayer server) {
                NetworkHooks.openScreen(server, autocal, buf -> buf.writeBlockPos(core));
            }
            return InteractionResult.CONSUME;
        }

        @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                net.minecraft.world.level.block.entity.BlockEntity blockEntity, ItemStack tool) {
            if (!level.isClientSide && !player.isCreative()) {
                popResource(level, pos, new ItemStack(RadioRegistration.AUTOCAL.get()));
            }
        }

        @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && !level.isClientSide) {
                BlockPos core = pos.below();
                if (level.getBlockState(core).is(RadioRegistration.AUTOCAL.get())) level.removeBlock(core, false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
