package com.hbm.port.block.door2;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GenericDoorBlock extends Block implements EntityBlock, ISpecialToolable, BombBlock {
    // The general screwdriver fallback must never rotate just one segment.
    static final DirectionProperty FACING = DirectionProperty.create("door_facing", Direction.Plane.HORIZONTAL);
    static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 48);
    final DoorType type;

    GenericDoorBlock(DoorType type) {
        super(Properties.of().strength(type.hardness, type.resistance).sound(SoundType.STONE)
                .pushReaction(PushReaction.BLOCK).noOcclusion().dynamicShape());
        this.type = type;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(part(), 0).setValue(OPEN, false));
    }

    IntegerProperty part() { return PART; }

    static final class Transition extends GenericDoorBlock {
        private static final IntegerProperty LARGE = IntegerProperty.create("part", 0, DoorType.TRANSITION_SEAL.cells.size() - 1);
        Transition() { super(DoorType.TRANSITION_SEAL); }
        @Override IntegerProperty part() { return LARGE; }
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, part(), OPEN);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos core = ctx.getClickedPos().relative(facing, -type.offset);
        Level level = ctx.getLevel();
        for (int i = 0; i < type.cells.size(); i++) {
            BlockPos p = core.offset(type.delta(i, facing));
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p)
                    || !level.getBlockState(p).canBeReplaced()) return null;
        }
        return defaultBlockState().setValue(FACING, facing).setValue(part(), type.cells.indexOf(new BlockPos(0, 0, -type.offset)));
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = pos.relative(facing, -type.offset);
        for (int i = 0; i < type.cells.size(); i++) {
            BlockPos p = core.offset(type.delta(i, facing));
            if (!p.equals(pos)) level.setBlock(p, state.setValue(part(), i), UPDATE_ALL);
        }
        if (level.getBlockEntity(core) instanceof GenericDoorEntity door) door.checkPower();
    }

    /** Builds every cell of a door around its core, for the structure templates that place only the core. */
    public void buildAt(LevelAccessor level, BlockPos core, Direction facing) {
        BlockState state = defaultBlockState().setValue(FACING, facing);
        for (int i = 0; i < type.cells.size(); i++) level.setBlock(core.offset(type.delta(i, facing)), state.setValue(part(), i), UPDATE_ALL);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(part()) == 0 ? new GenericDoorEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> entity) {
        return entity == Door2Registration.ENTITY.get() ? (l, p, s, be) -> ((GenericDoorEntity) be).tick() : null;
    }

    private int index(BlockState state) {
        int i = state.getValue(part());
        return i < type.cells.size() ? i : 0;
    }

    public GenericDoorEntity core(Level level, BlockPos pos, BlockState state) {
        BlockPos p = pos.subtract(type.delta(index(state), state.getValue(FACING)));
        return level.getBlockEntity(p) instanceof GenericDoorEntity door && door.type == type ? door : null;
    }

    /** The core block entity behind any part of a generic door, for the lock items. */
    public static BlockEntity coreEntity(Level level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof GenericDoorBlock door ? door.core(level, pos, state) : null;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        GenericDoorEntity door = core(level, pos, state);
        if (!level.isClientSide && door != null && !door.removing) {
            door.removing = true;
            Direction facing = state.getValue(FACING);
            for (int i = type.cells.size() - 1; i >= 0; i--) {
                BlockPos p = door.getBlockPos().offset(type.delta(i, facing));
                BlockState part = level.getBlockState(p);
                if (part.is(this) && part.getValue(part()) == i && part.getValue(FACING) == facing) level.removeBlock(p, false);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level.isClientSide) return;
        GenericDoorEntity door = core(level, pos, state);
        if (door != null && !door.removing) door.power(pos, level.hasNeighborSignal(pos));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            GenericDoorEntity door = core(level, pos, state);
            if (door == null || !door.tryToggle(player)) return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER || !player.isShiftKeyDown() || type.skins.length == 0) return false;
        GenericDoorEntity door = core(level, pos, level.getBlockState(pos));
        if (door == null) return false;
        if (!level.isClientSide) door.cycleSkin();
        return true;
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override public BombReturnCode explode(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        GenericDoorEntity door = state.is(this) ? core(level, pos, state) : null;
        return door != null && door.remoteToggle() ? BombReturnCode.TRIGGERED : BombReturnCode.ERROR_INCOMPATIBLE;
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return type.shape(index(state), state.getValue(FACING), state.getValue(OPEN), false);
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return type.shape(index(state), state.getValue(FACING), state.getValue(OPEN), true);
    }
}
