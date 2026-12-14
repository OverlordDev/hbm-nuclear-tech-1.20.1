package com.hbm.port.block.lighting;

import java.util.ArrayDeque;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Spotlight extends TritiumLamp {
    static final DirectionProperty FACING = BlockStateProperties.FACING;
    static final BooleanProperty BROKEN = BooleanProperty.create("broken");
    static final IntegerProperty JOIN = IntegerProperty.create("join", 0, 6);
    enum Type {
        INCANDESCENT("incandescent", 2, .25, .2, .15),
        FLUORO("fluoro", 8, .5, .5, .1),
        HALOGEN("halogen", 32, .35, .25, .2);

        final String id;
        final int length;
        final double x, y, z;

        Type(String id, int length, double x, double y, double z) {
            this.id = id;
            this.length = length;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    final Type type;
    private final boolean lit;

    Spotlight(String other, boolean lit, Type type) {
        super(other, lit, true, Properties.of().strength(.5F).noCollission());
        this.type = type;
        this.lit = lit;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BROKEN, JOIN);
    }

    @Override
    boolean broken(BlockState state) {
        return state.getValue(BROKEN);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connected(defaultBlockState().setValue(FACING, context.getClickedFace()), context.getLevel(), context.getClickedPos());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction dir = state.getValue(FACING);
        BlockPos support = pos.relative(dir.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, dir);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
        else super.neighborChanged(state, level, pos, block, from, moving);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState adjacent, LevelAccessor level, BlockPos pos, BlockPos from) {
        return connected(state, level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && level.getBlockState(pos) == state) {
            BlockState joined = connected(state, level, pos);
            if (joined != state) level.setBlock(pos, joined, UPDATE_CLIENTS);
        }
    }

    // RenderLight picks the first perpendicular neighbour, then checks the opposite end.
    private BlockState connected(BlockState state, BlockGetter level, BlockPos pos) {
        if (type != Type.FLUORO) return state;
        Direction facing = state.getValue(FACING);
        Direction right = facing.getAxis().isVertical() ? Direction.EAST : facing.getClockWise();
        Direction up = facing == Direction.UP ? Direction.SOUTH : facing == Direction.DOWN ? Direction.NORTH : Direction.UP;
        for (Direction dir : Direction.values()) {
            if (dir.getAxis() == facing.getAxis() || !level.getBlockState(pos.relative(dir)).is(this)) continue;
            boolean mid = level.getBlockState(pos.relative(dir.getOpposite())).is(this);
            int roll = dir == right ? 0 : dir == up ? 1 : dir == right.getOpposite() ? 2 : 3;
            return state.setValue(JOIN, mid ? 5 + roll % 2 : 1 + roll);
        }
        return state.setValue(JOIN, 0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction dir = state.getValue(FACING);
        double x = dir.getAxis() == Direction.Axis.X ? type.z : dir.getAxis() == Direction.Axis.Y ? type.y : type.x;
        double y = dir.getAxis() == Direction.Axis.Y ? type.z : type.y;
        double z = dir.getAxis() == Direction.Axis.Z ? type.z : type.x;
        double cx = .5 - dir.getStepX() * (.5 - x);
        double cy = .5 - dir.getStepY() * (.5 - y);
        double cz = .5 - dir.getStepZ() * (.5 - z);
        return Block.box(16 * (cx - x), 16 * (cy - y), 16 * (cz - z), 16 * (cx + x), 16 * (cy + y), 16 * (cz + z));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!broken(state)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(pos);
        while (!queue.isEmpty()) {
            BlockPos next = queue.remove();
            BlockState current = level.getBlockState(next);
            if (!current.is(this) || !broken(current)) continue;
            level.setBlock(next, (lit ? current : switched(current)).setValue(BROKEN, false), UPDATE_CLIENTS);
            for (Direction dir : Direction.values()) queue.add(next.relative(dir));
        }
        return InteractionResult.CONSUME;
    }
}
