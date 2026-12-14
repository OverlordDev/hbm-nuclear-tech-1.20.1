package com.hbm.port.block.drone;

import com.hbm.port.block.drone.DroneRegistration.Role;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class DroneWaypoint extends DroneDock {
    static final DirectionProperty FACING = BlockStateProperties.FACING;

    DroneWaypoint(Role role) {
        super(role);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction d = state.getValue(FACING);
        return box(d == Direction.EAST ? 0 : 6, d == Direction.UP ? 0 : 6, d == Direction.SOUTH ? 0 : 6,
                d == Direction.WEST ? 16 : 10, d == Direction.DOWN ? 16 : 10, d == Direction.NORTH ? 16 : 10);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction d = state.getValue(FACING);
        BlockPos behind = pos.relative(d.getOpposite());
        BlockState support = level.getBlockState(behind);
        return support.isFaceSturdy(level, behind, d) || !support.isAir() && support.isCollisionShapeFullBlock(level, behind);
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos neighbor) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (role != Role.TRANSPORT || player.getItemInHand(hand).is(DroneRegistration.LINKER.get())) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WaypointEntity waypoint) waypoint.addHeight(player.isShiftKeyDown() ? -1 : 1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
