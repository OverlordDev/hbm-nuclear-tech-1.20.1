package com.hbm.port.block.conveyor;

import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.blocks.network.BlockConveyorBendable}: the four straight belts and the
 * two curves.
 *
 * <p>Metadata mapping: the original used {@code 2..5} for the straight belt, {@code 6..9} for the
 * left curve and {@code 10..13} for the right curve, with {@code meta - curve * 4} as the base
 * facing. The port keeps {@code FACING} (the original base meta) plus {@link #CURVE}; every
 * routing helper below is the original arithmetic translated one to one.</p>
 */
public abstract class BendableConveyorBlock extends ConveyorBlockBase {
    public static final EnumProperty<ConveyorCurve> CURVE = EnumProperty.create("curve", ConveyorCurve.class);

    protected BendableConveyorBlock(Properties properties) {
        super(properties);
    }

    /** {@code getPathDirection}: 0 straight, 1 left, 2 right. */
    public static int pathDirection(ConveyorCurve curve) {
        return curve == ConveyorCurve.LEFT ? 1 : curve == ConveyorCurve.RIGHT ? 2 : 0;
    }

    /** The original's metadata value for a state, kept for the wand/legacy mapping. */
    public static int legacyMeta(BlockState state) {
        return state.getValue(FACING).get3DDataValue() + pathDirection(state.getValue(CURVE)) * 4;
    }

    @Override
    public Direction getInputDirection(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public Direction getOutputDirection(BlockState state) {
        Direction primary = this.getInputDirection(state).getOpposite();
        ConveyorCurve curve = state.getValue(CURVE);
        if (curve == ConveyorCurve.RIGHT) return primary.getClockWise();
        if (curve == ConveyorCurve.LEFT) return primary.getCounterClockWise();
        return primary;
    }

    @Override
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        BlockState state = level.getBlockState(pos);
        Direction primary = state.getValue(FACING);
        ConveyorCurve curve = state.getValue(CURVE);

        if (curve != ConveyorCurve.STRAIGHT) {
            int dir = pathDirection(curve) - 1;
            double ix = pos.getX() + 0.5D;
            double iz = pos.getZ() + 0.5D;
            Direction secondary = primary.getClockWise();

            ix -= -primary.getStepX() * 0.5D + secondary.getStepX() * (0.5D - dir);
            iz -= -primary.getStepZ() * 0.5D + secondary.getStepZ() * (0.5D - dir);

            double dX = Math.abs(itemPos.x - ix);
            double dZ = Math.abs(itemPos.z - iz);

            if (dX + dZ >= 1.0D) {
                return dir == 0 ? secondary.getOpposite() : secondary;
            }
        }

        return primary;
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        return super.mirror(state, mirror).setValue(CURVE, switch (state.getValue(CURVE)) {
            case LEFT -> ConveyorCurve.RIGHT;
            case RIGHT -> ConveyorCurve.LEFT;
            default -> ConveyorCurve.STRAIGHT;
        });
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CURVE);
    }

    /**
     * {@code BlockConveyorBendable.onScrew} (and {@code BlockConveyor.onScrew}): a screwdriver
     * turns the belt clockwise; shift turns the curve and, on the plain conveyor only, turns a
     * right curve into a lift.
     */
    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX,
            float hitY, float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER) return false;
        if (level.isClientSide) return true;

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BendableConveyorBlock belt)) return false;

        if (!player.isShiftKeyDown()) {
            level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), 3);
        } else if (belt.bendsIntoLift() && state.getValue(CURVE) == ConveyorCurve.RIGHT) {
            level.setBlock(pos, ConveyorRegistration.CONVEYOR_LIFT.get().defaultBlockState()
                    .setValue(FACING, state.getValue(FACING)), 3);
        } else {
            level.setBlock(pos, state.setValue(CURVE, state.getValue(CURVE).next()), 3);
        }
        return true;
    }

    /** {@code BlockConveyor.onScrew}'s right-curve-to-lift conversion; only the plain conveyor has it. */
    protected boolean bendsIntoLift() {
        return false;
    }
}
