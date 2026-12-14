package com.hbm.port.block.watz;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class WatzPump extends Block {
    static final BooleanProperty TOP = BooleanProperty.create("top");
    WatzPump() {
        super(WatzRegistration.metal().noOcclusion());
        registerDefaultState(defaultBlockState().setValue(TOP, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(TOP); }
    @Override public RenderShape getRenderShape(BlockState state) { return state.getValue(TOP) ? RenderShape.INVISIBLE : RenderShape.MODEL; }
    @Override public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(TOP) ? Block.box(0, 15, 0, 16, 16, 16) : Shapes.empty();
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos top = context.getClickedPos().above();
        return context.getLevel().isInWorldBounds(top) && context.getLevel().getBlockState(top).canBeReplaced() ? defaultBlockState() : null;
    }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!state.getValue(TOP) && level.getBlockState(pos.above()).canBeReplaced()) level.setBlockAndUpdate(pos.above(), state.setValue(TOP, true));
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && !level.isClientSide) {
            boolean top = state.getValue(TOP);
            BlockPos partner = top ? pos.below() : pos.above();
            BlockState other = level.getBlockState(partner);
            if (other.is(this) && other.getValue(TOP) != top) level.removeBlock(partner, false);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
