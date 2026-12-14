package com.hbm.port.block.conveyor;

import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.network.BlockConveyorLift}.
 *
 * <p>A lift column moves items up: every segment that is not the top of the column returns
 * {@code DOWN} as its travel direction, which means the item advances upward. The top segment
 * returns its own facing, so the item is pushed out horizontally towards the opposite side. The
 * collision and outline box is {@code (0, 0, 0, 1, 0.5, 1)} on the top segment and the full cube
 * everywhere else, exactly the original {@code setBlockBoundsBasedOnState} /
 * {@code getCollisionBoundingBoxFromPool} pair.</p>
 */
public class ConveyorLiftBlock extends ConveyorBlockBase {
    public ConveyorLiftBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction getInputDirection(BlockState state) {
        return Direction.DOWN;
    }

    @Override
    public Direction getOutputDirection(BlockState state) {
        return Direction.UP;
    }

    /**
     * {@code BlockConveyorLift.getTravelDirection}: the top segment returns
     * {@code ForgeDirection.getOrientation(meta)}, i.e. the block's own {@code FACING}, not its
     * overridden {@code DOWN} input side.
     */
    @Override
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        if (!this.isTop(level, pos)) return Direction.DOWN;
        return level.getBlockState(pos).getValue(FACING);
    }

    @Override
    public Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        if (!this.isTop(level, pos)) {
            return new Vec3(pos.getX() + 0.5D, itemPos.y, pos.getZ() + 0.5D);
        }
        return super.getClosestSnappingPosition(level, pos, itemPos);
    }

    /**
     * {@code BlockConveyorLift.getTravelDirection}: {@code bottom = !(below instanceof
     * IConveyorBelt)}, {@code top = !(above instanceof IConveyorBelt) && !bottom &&
     * !(above instanceof IEnterableBlock)}.
     */
    protected boolean isTop(BlockGetter level, BlockPos pos) {
        boolean bottom = !(level.getBlockState(pos.below()).getBlock() instanceof IConveyorBelt);
        return !(level.getBlockState(pos.above()).getBlock() instanceof IConveyorBelt)
                && !bottom
                && !(level.getBlockState(pos.above()).getBlock() instanceof IEnterableBlock);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.isTop(level, pos) ? LIFT_TOP_SHAPE : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return this.isTop(level, pos) ? LIFT_TOP_SHAPE : Shapes.block();
    }

    /** {@code BlockConveyorLift.onScrew}: rotate, or shift-click back into a chute. */
    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX,
            float hitY, float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER) return false;
        if (level.isClientSide) return true;

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ConveyorLiftBlock)) return false;

        if (!player.isShiftKeyDown()) {
            level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), 3);
        } else {
            level.setBlock(pos, ConveyorRegistration.CONVEYOR_CHUTE.get().defaultBlockState()
                    .setValue(FACING, state.getValue(FACING)), 3);
        }
        return true;
    }
}
