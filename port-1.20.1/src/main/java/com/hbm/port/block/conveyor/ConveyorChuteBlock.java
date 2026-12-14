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
 * Port of {@code com.hbm.blocks.network.BlockConveyorChute}.
 *
 * <p>The chute is a full cube that moves items down when it is part of a vertical run: if the block
 * below is a conveyor belt or an enterable block the speed is multiplied by five, and if the item
 * is still above {@code y + 0.25} the speed is multiplied by three. In both cases the travel
 * direction becomes {@code UP}, which means the item travels down (the direction names the side
 * the item comes from). A chute with nothing below and no item above behaves like a regular belt:
 * it travels opposite its facing at the base speed.</p>
 */
public class ConveyorChuteBlock extends ConveyorBlockBase {
    public ConveyorChuteBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Vec3 getTravelLocation(BlockGetter level, BlockPos pos, Vec3 itemPos, double speed) {
        Block below = level.getBlockState(pos.below()).getBlock();
        if (below instanceof IConveyorBelt || below instanceof IEnterableBlock) {
            speed *= 5.0D;
        } else if (itemPos.y > pos.getY() + 0.25D) {
            speed *= 3.0D;
        }
        return super.getTravelLocation(level, pos, itemPos, speed);
    }

    @Override
    public Direction getInputDirection(BlockState state) {
        return Direction.UP;
    }

    @Override
    public Direction getOutputDirection(BlockState state) {
        return Direction.DOWN;
    }

    /**
     * {@code BlockConveyorChute.getTravelDirection}: the original fell back to
     * {@code ForgeDirection.getOrientation(meta)}, i.e. the block's own {@code FACING}, not its
     * overridden {@code UP} input side.
     */
    @Override
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        if (this.isVertical(level, pos, itemPos)) return Direction.UP;
        return level.getBlockState(pos).getValue(FACING);
    }

    @Override
    public Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        if (this.isVertical(level, pos, itemPos)) {
            return new Vec3(pos.getX() + 0.5D, itemPos.y, pos.getZ() + 0.5D);
        }
        return super.getClosestSnappingPosition(level, pos, itemPos);
    }

    /**
     * {@code BlockConveyorChute.getTravelDirection}'s condition. The original repeated it in the
     * snapping method; the speed split in {@link #getTravelLocation} is separate (5x below, 3x
     * above) exactly like the original.
     */
    protected boolean isVertical(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        Block below = level.getBlockState(pos.below()).getBlock();
        return below instanceof IConveyorBelt || below instanceof IEnterableBlock
                || itemPos.y > pos.getY() + 0.25D;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return Shapes.block();
    }

    /** {@code BlockConveyorChute.onScrew}: rotate, or shift-click back into a regular conveyor. */
    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX,
            float hitY, float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER) return false;
        if (level.isClientSide) return true;

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ConveyorChuteBlock)) return false;

        if (!player.isShiftKeyDown()) {
            level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), 3);
        } else {
            level.setBlock(pos, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                    .setValue(FACING, state.getValue(FACING))
                    .setValue(BendableConveyorBlock.CURVE, ConveyorCurve.STRAIGHT), 3);
        }
        return true;
    }
}
