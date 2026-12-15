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

/** Port of {@code com.hbm.blocks.network.RadioTelex} and its dummy block (dimensions {0,0,0,0,1,0}). */
public class RadioTelexBlock extends Block implements EntityBlock {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    RadioTelexBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    /** Original fillSpace puts the dummy one cell clockwise from the core's facing. */
    static BlockPos dummyPos(BlockPos core, BlockState state) {
        return core.relative(state.getValue(FACING).getClockWise());
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        BlockPos dummy = dummyPos(context.getClickedPos(), state);
        if (context.getLevel().isOutsideBuildHeight(dummy) || !context.getLevel().getBlockState(dummy).canBeReplaced()) return null;
        return state;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) level.setBlock(dummyPos(pos, state), RadioRegistration.TELEX_PART.get().defaultBlockState(), 3);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioTelexEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != RadioRegistration.TELEX_ENTITY.get() ? null
                : (l, p, s, t) -> ((RadioTelexEntity) t).tick();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof RadioTelexEntity telex && player instanceof ServerPlayer server) {
            NetworkHooks.openScreen(server, telex, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockPos dummy = dummyPos(pos, state);
            if (level.getBlockState(dummy).is(RadioRegistration.TELEX_PART.get())) level.removeBlock(dummy, false);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    public static final class Part extends Block {
        Part(Properties properties) {
            super(properties);
        }

        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

        static BlockPos findCore(Level level, BlockPos partPos) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos core = partPos.relative(dir);
                BlockState state = level.getBlockState(core);
                if (state.is(RadioRegistration.TELEX.get()) && dummyPos(core, state).equals(partPos)) return core;
            }
            return null;
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (player.isShiftKeyDown()) return InteractionResult.PASS;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            BlockPos core = findCore(level, pos);
            if (core != null && level.getBlockEntity(core) instanceof RadioTelexEntity telex
                    && player instanceof ServerPlayer server) {
                NetworkHooks.openScreen(server, telex, buf -> buf.writeBlockPos(core));
            }
            return InteractionResult.CONSUME;
        }

        @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                net.minecraft.world.level.block.entity.BlockEntity blockEntity, ItemStack tool) {
            if (!level.isClientSide && !player.isCreative()) {
                popResource(level, pos, new ItemStack(RadioRegistration.TELEX.get()));
            }
        }

        @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!state.is(next.getBlock()) && !level.isClientSide) {
                BlockPos core = findCore(level, pos);
                if (core != null) level.removeBlock(core, false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
