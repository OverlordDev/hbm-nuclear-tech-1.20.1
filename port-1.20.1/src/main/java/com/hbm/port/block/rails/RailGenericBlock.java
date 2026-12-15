package com.hbm.port.block.rails;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the original {@code RailGeneric} family ({@code RailGeneric} and {@code RailBooster}).
 * The 1.7.10 rail shape property, placement, slope and curve logic is the vanilla
 * {@code BlockRailBase(false)} behaviour that 1.20.1 {@link BaseRailBlock} provides.
 */
public class RailGenericBlock extends BaseRailBlock {
    public static final float BASE_SPEED = 0.4F;
    public static final EnumProperty<RailShape> SHAPE = BlockStateProperties.RAIL_SHAPE;

    public final float maxSpeed;
    /** Original {@code flexible}: selects the turned texture and the tooltip line, not the rail hook. */
    public final boolean flexible;
    /** Original {@code slopable}: the tooltip line only; {@code canMakeSlopes} always returned true. */
    public final boolean slopable;
    public final boolean booster;
    public final String texture;
    public final String turnedTexture;

    public RailGenericBlock(Properties properties, float maxSpeed, boolean flexible, boolean slopable,
            boolean booster, String texture, String turnedTexture) {
        super(false, properties);
        this.maxSpeed = maxSpeed;
        this.flexible = flexible;
        this.slopable = slopable;
        this.booster = booster;
        this.texture = texture;
        this.turnedTexture = turnedTexture;
        registerDefaultState(stateDefinition.any().setValue(SHAPE, RailShape.NORTH_SOUTH)
                .setValue(WATERLOGGED, Boolean.FALSE));
    }

    /**
     * 1.7.10 {@code BlockRailBase.onNeighborBlockChange} recomputed the shape of flexible
     * (unpowered) rails whenever a neighbour changed; 1.20.1's {@code RailBlock} only does so for
     * signal sources, so always refresh the direction here.
     */
    @Override
    protected void updateState(BlockState state, Level level, BlockPos pos, Block neighbor) {
        updateDir(level, pos, state, false);
    }

    @Override
    public Property<RailShape> getShapeProperty() {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, WATERLOGGED);
    }

    /**
     * Original {@code RailGeneric.isFlexibleRail} returned {@code !isPowered()}; with
     * {@code super(false)} that is always true, including for the high speed and booster rails
     * whose {@code flexible} flag only changes their texture and tooltip.
     */
    @Override
    public boolean isFlexibleRail(BlockState state, BlockGetter level, BlockPos pos) {
        return !isStraight();
    }

    @Override
    public boolean canMakeSlopes(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public float getRailMaxSpeed(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        return maxSpeed;
    }

    @Override
    public void onMinecartPass(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        if (booster) {
            Vec3 motion = cart.getDeltaMovement();
            cart.setDeltaMovement(motion.x * 1.15F, motion.y * 1.15F, motion.z * 1.15F);
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_180 -> state.setValue(SHAPE, rotateShape180(state.getValue(SHAPE)));
            case COUNTERCLOCKWISE_90 -> state.setValue(SHAPE, rotateShapeCCW(state.getValue(SHAPE)));
            case CLOCKWISE_90 -> state.setValue(SHAPE, rotateShapeCW(state.getValue(SHAPE)));
            default -> state;
        };
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        RailShape shape = state.getValue(SHAPE);
        if (mirror == Mirror.LEFT_RIGHT) {
            return switch (shape) {
                case ASCENDING_NORTH -> state.setValue(SHAPE, RailShape.ASCENDING_SOUTH);
                case ASCENDING_SOUTH -> state.setValue(SHAPE, RailShape.ASCENDING_NORTH);
                case SOUTH_EAST -> state.setValue(SHAPE, RailShape.NORTH_EAST);
                case SOUTH_WEST -> state.setValue(SHAPE, RailShape.NORTH_WEST);
                case NORTH_WEST -> state.setValue(SHAPE, RailShape.SOUTH_WEST);
                case NORTH_EAST -> state.setValue(SHAPE, RailShape.SOUTH_EAST);
                default -> state;
            };
        }
        return switch (shape) {
            case ASCENDING_EAST -> state.setValue(SHAPE, RailShape.ASCENDING_WEST);
            case ASCENDING_WEST -> state.setValue(SHAPE, RailShape.ASCENDING_EAST);
            case SOUTH_EAST -> state.setValue(SHAPE, RailShape.SOUTH_WEST);
            case SOUTH_WEST -> state.setValue(SHAPE, RailShape.SOUTH_EAST);
            case NORTH_WEST -> state.setValue(SHAPE, RailShape.NORTH_EAST);
            case NORTH_EAST -> state.setValue(SHAPE, RailShape.NORTH_WEST);
            default -> state;
        };
    }

    private static RailShape rotateShape180(RailShape shape) {
        return switch (shape) {
            case ASCENDING_EAST -> RailShape.ASCENDING_WEST;
            case ASCENDING_WEST -> RailShape.ASCENDING_EAST;
            case ASCENDING_NORTH -> RailShape.ASCENDING_SOUTH;
            case ASCENDING_SOUTH -> RailShape.ASCENDING_NORTH;
            case SOUTH_EAST -> RailShape.NORTH_WEST;
            case SOUTH_WEST -> RailShape.NORTH_EAST;
            case NORTH_WEST -> RailShape.SOUTH_EAST;
            case NORTH_EAST -> RailShape.SOUTH_WEST;
            default -> shape;
        };
    }

    private static RailShape rotateShapeCCW(RailShape shape) {
        return switch (shape) {
            case ASCENDING_EAST -> RailShape.ASCENDING_NORTH;
            case ASCENDING_WEST -> RailShape.ASCENDING_SOUTH;
            case ASCENDING_NORTH -> RailShape.ASCENDING_WEST;
            case ASCENDING_SOUTH -> RailShape.ASCENDING_EAST;
            case SOUTH_EAST -> RailShape.NORTH_EAST;
            case SOUTH_WEST -> RailShape.SOUTH_EAST;
            case NORTH_WEST -> RailShape.SOUTH_WEST;
            case NORTH_EAST -> RailShape.NORTH_WEST;
            case NORTH_SOUTH -> RailShape.EAST_WEST;
            case EAST_WEST -> RailShape.NORTH_SOUTH;
        };
    }

    private static RailShape rotateShapeCW(RailShape shape) {
        return switch (shape) {
            case ASCENDING_EAST -> RailShape.ASCENDING_SOUTH;
            case ASCENDING_WEST -> RailShape.ASCENDING_NORTH;
            case ASCENDING_NORTH -> RailShape.ASCENDING_EAST;
            case ASCENDING_SOUTH -> RailShape.ASCENDING_WEST;
            case SOUTH_EAST -> RailShape.SOUTH_WEST;
            case SOUTH_WEST -> RailShape.NORTH_WEST;
            case NORTH_WEST -> RailShape.NORTH_EAST;
            case NORTH_EAST -> RailShape.SOUTH_EAST;
            case NORTH_SOUTH -> RailShape.EAST_WEST;
            case EAST_WEST -> RailShape.NORTH_SOUTH;
        };
    }
}
