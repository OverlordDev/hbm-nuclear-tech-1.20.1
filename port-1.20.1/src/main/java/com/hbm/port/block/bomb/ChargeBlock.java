package com.hbm.port.block.bomb;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.BlockChargeBase} with the four original subclasses.
 *
 * <p>The charge is a 6/16 thick panel glued to the face that was clicked; the blockstate
 * {@link #FACING} is that clicked face, so the panel occupies the opposite side of the cell. It has
 * no collision, no loot table ({@code getItemDropped() == null}) and drops nothing when broken.</p>
 *
 * <p>Kept behaviour: right-click cycles the timer through 100, 200, 300, 600, 1200, 3600, 6000 and
 * back to 0 ticks; sneak-right-click starts the timer when it is non-zero; the server tick pings
 * every 20 ticks and detonates at zero; a support block disappearing removes the charge; breaking
 * the block without the defuser detonates it (this is the original {@code breakBlock} explosion,
 * including the extra pop of a charge destroyed by an explosion). The defuser screw action is
 * implemented through {@link ISpecialToolable} for a future defuser item.</p>
 */
public class ChargeBlock extends BaseEntityBlock implements BombBlock, ExplosiveBlock, ISpecialToolable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** {@code TileEntityCharge.timer} cycle, in ticks. */
    public static final int[] TIMER_STEPS = {100, 200, 300, 600, 1200, 3600, 6000};
    private static final ThreadLocal<Boolean> SILENT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private final ChargeKind kind;

    public ChargeBlock(Properties properties, ChargeKind kind) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public ChargeKind kind() { return this.kind; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos support = pos.relative(facing.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, facing);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide && !state.canSurvive(level, pos)) level.removeBlock(pos, false);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && !SILENT.get()) {
            this.explode(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChargeBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ExplosivesRegistration.CHARGE_ENTITY.get(),
                        ChargeBlockEntity::serverTick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double low = 0D;
        double high = 6D / 16D;
        return switch (state.getValue(FACING)) {
            case UP -> Shapes.box(0D, low, 0D, 1D, high, 1D);
            case DOWN -> Shapes.box(0D, 1D - high, 0D, 1D, 1D, 1D);
            case NORTH -> Shapes.box(0D, 0D, 1D - high, 1D, 1D, 1D);
            case SOUTH -> Shapes.box(0D, 0D, low, 1D, 1D, high);
            case WEST -> Shapes.box(1D - high, 0D, 0D, 1D, 1D, 1D);
            case EAST -> Shapes.box(low, 0D, 0D, high, 1D, 1D);
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof ChargeBlockEntity charge)) return InteractionResult.PASS;
        if (charge.started) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (charge.timer > 0) charge.started = true;
        } else {
            charge.timer = nextTimer(charge.timer);
        }
        charge.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
        return InteractionResult.PASS;
    }

    /** {@code onBlockActivated}: 0 -> 100 -> 200 -> 300 -> 600 -> 1200 -> 3600 -> 6000 -> 0. */
    public static int nextTimer(int timer) {
        if (timer == 0) return TIMER_STEPS[0];
        for (int i = 0; i < TIMER_STEPS.length - 1; i++) {
            if (timer == TIMER_STEPS[i]) return TIMER_STEPS[i + 1];
        }
        return 0;
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        removeSilently(level, pos);
        this.kind.explode(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        return BombReturnCode.DETONATED;
    }

    @Override
    public void explodeEntity(Level level, double x, double y, double z, PrimedExplosiveEntity entity) {
        this.explode(level, BlockPos.containing(x, y, z));
    }

    @Override
    public void onBlownUp(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, null, this);
        entity.fuse = 0;
        entity.detonateOnCollision = false;
        level.addFreshEntity(entity);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        this.onBlownUp(level, pos, level.getBlockState(pos));
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) { return false; }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX,
            float hitY, float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.DEFUSER || level.isClientSide) return false;
        if (level.getBlockEntity(pos) instanceof ChargeBlockEntity charge && charge.started) {
            charge.started = false;
            charge.setChanged();
            level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
        } else {
            removeSilently(level, pos);
            Block.popResource(level, pos, new ItemStack(this));
        }
        return true;
    }

    /** Removes the charge without re-entering the {@code breakBlock} explosion. */
    public static void removeSilently(Level level, BlockPos pos) {
        boolean previous = SILENT.get();
        SILENT.set(Boolean.TRUE);
        try {
            level.removeBlock(pos, false);
        } finally {
            SILENT.set(previous);
        }
    }
}
