package com.hbm.port.block.deco2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

class DisplayBlock extends Block implements EntityBlock {
    DisplayBlock() { super(Properties.of().strength(2, 10).requiresCorrectToolForDrops().noOcclusion()); }

    @Override public DisplayEntity newBlockEntity(BlockPos pos, BlockState state) { return new DisplayEntity(pos, state); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown()
                || !(level.getBlockEntity(pos) instanceof DisplayEntity display)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() == display.item().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            player.setItemInHand(hand, display.item().copy());
            display.display(held.copy());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this) && level.getBlockEntity(pos) instanceof DisplayEntity display && !display.item().isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + .5, pos.getY(), pos.getZ() + .5, display.item().copy()));
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block changed, BlockPos from, boolean moving) {
        if (!level.isClientSide && state.is(Deco2PropsRegistration.PEDESTAL.get()) && level.hasNeighborSignal(pos)) {
            PedestalRecipes.activate(level, pos);
        }
    }

    static final class Skeleton extends DisplayBlock {
        static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getCounterClockWise());
        }

        @Override public BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override public BlockState mirror(BlockState state, Mirror mirror) {
            return rotate(state, mirror.getRotation(state.getValue(FACING)));
        }
    }
}
