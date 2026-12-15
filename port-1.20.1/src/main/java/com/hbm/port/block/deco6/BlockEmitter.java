package com.hbm.port.block.deco6;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

final class BlockEmitter extends PartEmitter {
    static final DirectionProperty FACING = BlockStateProperties.FACING;
    // ItemDye.field_150922_c in modern dye ID order (white through black).
    private static final int[] COLORS = {15790320, 15435844, 12801229, 6719955, 14602026, 4312372, 14188952, 4408131,
            11250603, 2651799, 8073150, 2437522, 5320730, 3887386, 11743532, 1973019};

    BlockEmitter() {
        super(Deco6Registration.open(20));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        Direction dir = context.getHorizontalDirection().getOpposite();
        if (player != null && Math.abs(player.getX() - pos.getX()) < 2 && Math.abs(player.getZ() - pos.getZ()) < 2) {
            if (player.getEyeY() - pos.getY() > 2) dir = Direction.UP;
            if (player.getEyeY() < pos.getY()) dir = Direction.DOWN;
        }
        return defaultBlockState().setValue(FACING, dir);
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof DyeItem dye)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EmitterEntity e) {
            e.color = COLORS[dye.getDyeColor().getId()];
            e.sync();
            stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
