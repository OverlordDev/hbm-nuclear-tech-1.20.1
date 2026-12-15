package com.hbm.port.block.gases;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.gas.BlockGasBase} (MaterialGas, hardness 0, resistance 0,
 * no collision, no occlusion, replaceable, invisible render type -1 outside chlorine).
 *
 * <p>The original metadata flag ({@code meta == 0} active, {@code meta != 0} dormant until a
 * neighbour changes) is the {@link #DORMANT} block state property. A newly placed active gas
 * schedules its first tick in 10 ticks, exactly like {@code onBlockAdded}. A dormant gas does not
 * tick until {@link #neighborChanged} clears the flag (except flammable/explosive, whose original
 * override never clears it and only reacts to fire sources). Moving a gas through
 * {@link #tryMove} places it with the original default metadata 0 and schedules it with
 * {@link #getDelay}; the placement tick is suppressed for that internal move so the port's single
 * pending tick per position carries {@code getDelay} instead of the 10-tick placement delay.</p>
 */
public abstract class GasBlock extends Block {
    /** Original metadata bit: 0 active, non-zero dormant. */
    public static final BooleanProperty DORMANT = BooleanProperty.create("dormant");
    private static boolean suppressPlacementTick;
    private final float red;
    private final float green;
    private final float blue;

    protected GasBlock(float red, float green, float blue, Properties properties) {
        super(properties);
        this.red = red;
        this.green = green;
        this.blue = blue;
        registerDefaultState(this.stateDefinition.any().setValue(DORMANT, false));
    }

    /** Original ashglasses cloud particle colour channels, kept for the particle/data contract. */
    public float red() { return this.red; }
    public float green() { return this.green; }
    public float blue() { return this.blue; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DORMANT);
    }

    /** {@code canCollideCheck == false}: the gas has no outline/selection shape either. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** {@code BlockGasBase.onBlockAdded}: active gas schedules its first update in 10 ticks. */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level.isClientSide || suppressPlacementTick || state.getValue(DORMANT)) return;
        if (!oldState.is(this) || oldState.getValue(DORMANT)) level.scheduleTick(pos, this, 10);
    }

    /** {@code BlockGasBase.onNeighborBlockChange}: a dormant gas wakes on any neighbour change. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
            BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide || !state.getValue(DORMANT)) return;
        setStateWithoutPlaceTick(level, pos, state.setValue(DORMANT, false));
        level.scheduleTick(pos, this, 10);
    }

    static void setStateWithoutPlaceTick(Level level, BlockPos pos, BlockState state) {
        boolean previous = suppressPlacementTick;
        suppressPlacementTick = true;
        try {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        } finally {
            suppressPlacementTick = previous;
        }
    }

    static void removeGas(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** {@code BlockGasBase.updateTick}. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isClientSide) return;
        if (!tryMove(level, pos, getFirstDirection(level, pos, random), random)) {
            if (!tryMove(level, pos, getSecondDirection(level, pos, random), random)) {
                level.scheduleTick(pos, this, getDelay(level, random));
            }
        }
    }

    public abstract Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random);

    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return getFirstDirection(level, pos, random);
    }

    /** {@code BlockGasBase.tryMove}: moves only into plain air, never into cave air or fluids. */
    public boolean tryMove(ServerLevel level, BlockPos pos, Direction dir, RandomSource random) {
        BlockPos target = pos.relative(dir);
        if (level.getBlockState(target).is(Blocks.AIR)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            boolean previous = suppressPlacementTick;
            suppressPlacementTick = true;
            try {
                level.setBlock(target, defaultBlockState(), Block.UPDATE_ALL);
            } finally {
                suppressPlacementTick = previous;
            }
            level.scheduleTick(target, this, getDelay(level, random));
            return true;
        }
        return false;
    }

    public int getDelay(Level level, RandomSource random) {
        return 2;
    }

    /** {@code BlockGasBase.randomHorizontal}: ForgeDirection orientations 2..5. */
    public Direction randomHorizontal(RandomSource random) {
        return Direction.from3DDataValue(random.nextInt(4) + 2);
    }

    /** {@code ForgeDirection.getOrientation(random.nextInt(6))}: DOWN, UP, NORTH, SOUTH, WEST, EAST. */
    public static Direction randomDirection(RandomSource random) {
        return Direction.from3DDataValue(random.nextInt(6));
    }
}
