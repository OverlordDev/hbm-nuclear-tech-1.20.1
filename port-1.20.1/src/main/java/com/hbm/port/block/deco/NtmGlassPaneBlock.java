package com.hbm.port.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of com.hbm.blocks.generic.BlockNTMGlassPane. The original was a BlockPane that also
 * connected to any BlockNTMGlass block; {@code IronBarsBlock.attachsTo} is final in 1.20.1, so the
 * pane is built directly on CrossCollisionBlock to keep that extra connection rule. The original
 * light opacity of 1 is kept, and dropping is handled by the loot tables (the glass pane dropped
 * nothing, the laminate pane dropped itself).
 */
public class NtmGlassPaneBlock extends CrossCollisionBlock {
    public NtmGlassPaneBlock(Properties properties) {
        super(1.0F, 1.0F, 16.0F, 16.0F, 16.0F, properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        FluidState fluid = level.getFluidState(pos);
        BlockPos north = pos.north();
        BlockPos south = pos.south();
        BlockPos west = pos.west();
        BlockPos east = pos.east();
        BlockState northState = level.getBlockState(north);
        BlockState southState = level.getBlockState(south);
        BlockState westState = level.getBlockState(west);
        BlockState eastState = level.getBlockState(east);
        return this.defaultBlockState()
                .setValue(NORTH, attachesTo(northState, northState.isFaceSturdy(level, north, Direction.SOUTH)))
                .setValue(SOUTH, attachesTo(southState, southState.isFaceSturdy(level, south, Direction.NORTH)))
                .setValue(WEST, attachesTo(westState, westState.isFaceSturdy(level, west, Direction.EAST)))
                .setValue(EAST, attachesTo(eastState, eastState.isFaceSturdy(level, east, Direction.WEST)))
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return facing.getAxis().isHorizontal()
                ? state.setValue(PROPERTY_BY_DIRECTION.get(facing), attachesTo(facingState, facingState.isFaceSturdy(level, facingPos, facing.getOpposite())))
                : super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    /**
     * The original canPaneConnectTo: a normal pane connection, plus a connection to every
     * BlockNTMGlass block and to other NTM glass panes.
     */
    public boolean attachesTo(BlockState state, boolean solidSide) {
        if (state.getBlock() instanceof NtmGlassBlock || state.getBlock() instanceof NtmGlassPaneBlock) return true;
        return !isExceptionForConnection(state) && solidSide;
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** The original setLightOpacity(1). */
    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, WEST, SOUTH, WATERLOGGED);
    }
}
