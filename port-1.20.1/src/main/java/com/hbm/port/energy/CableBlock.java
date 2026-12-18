package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyConnector;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.network.BlockCable} for {@code red_cable}.
 *
 * <p>The original computed its bounding box from {@code Library.canConnect}, so the cable grew an
 * arm into every neighbouring energy handler that accepted the connection. That geometry is
 * ported here as six boolean block state properties driving a multipart blockstate and a cached
 * voxel shape. The 5.5/16 core is always drawn.</p>
 */
public class CableBlock extends BaseEntityBlock {
    private static final double MIN = 5.5D / 16D;
    private static final double MAX = 10.5D / 16D;

    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");
    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Map.of(
            Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH,
            Direction.WEST, WEST, Direction.UP, UP, Direction.DOWN, DOWN);

    private static final VoxelShape CORE = Shapes.box(MIN, MIN, MIN, MAX, MAX, MAX);
    private static final VoxelShape[] ARM = new VoxelShape[6];
    /** Shape per 6-bit connection mask, filled lazily. */
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (Direction direction : Direction.values()) {
            double[] from = {MIN, MIN, MIN};
            double[] to = {MAX, MAX, MAX};
            int axis = direction.getAxis().ordinal();
            if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) to[axis] = 1D;
            else from[axis] = 0D;
            ARM[direction.ordinal()] = Shapes.box(from[0], from[1], from[2], to[0], to[1], to[2]);
        }
    }

    public CableBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** {@code Library.canConnect}: the neighbour must be an energy handler that accepts this side. */
    public static boolean canConnectTo(LevelReader level, BlockPos pos, Direction direction) {
        BlockEntity tile = level.getBlockEntity(pos.relative(direction));
        IEnergyConnector other = tile instanceof IEnergyProxy proxy ? proxy.getEnergyHandler()
                : tile instanceof IEnergyConnector connector ? connector : null;
        return other != null && other.canConnect(direction.getOpposite());
    }

    private static BlockState withConnections(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), canConnectTo(level, pos, direction));
        }
        return state;
    }

    private static VoxelShape shape(BlockState state) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (state.getValue(PROPERTY_BY_DIRECTION.get(direction))) mask |= 1 << direction.ordinal();
        }
        VoxelShape cached = SHAPES[mask];
        if (cached == null) {
            VoxelShape shape = CORE;
            for (Direction direction : Direction.values()) {
                if ((mask & (1 << direction.ordinal())) != 0) shape = Shapes.or(shape, ARM[direction.ordinal()]);
            }
            SHAPES[mask] = cached = shape;
        }
        return cached;
    }

    /** The connected shape for the given state; exposed for the render/shape regression test. */
    public static VoxelShape getConnectedShape(BlockState state) {
        return shape(state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide) return;
        BlockState connected = withConnections(state, level, pos);
        // Flag 2 updates clients; neighbours do not need a second update from a shape change.
        if (connected != state) level.setBlock(pos, connected, 2);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos neighborPos, boolean movedByPiston) {
        if (!level.isClientSide) {
            BlockState connected = withConnections(state, level, pos);
            if (connected != state) level.setBlock(pos, connected, 2);
        }
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, EnergyRegistration.RED_CABLE_ENTITY.get(), CableEntity::serverTick);
    }
}
