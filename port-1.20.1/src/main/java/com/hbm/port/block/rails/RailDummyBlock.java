package com.hbm.port.block.rails;

import com.hbm.port.entity.train.ItemTrain;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Port of the original {@code BlockDummyable} multiblock rails. A rail is one core block
 * ({@code part=false}, {@code facing} = placement direction) surrounded by thin dummy cells
 * ({@code part=true}, {@code facing} = original dummy metadata, the outward direction from the
 * core). The cell layouts, placement check, refund, break-time collapse and switch state follow
 * the original classes.
 */
public abstract class RailDummyBlock extends Block implements IRailNTM, EntityBlock {
    public static final BooleanProperty PART = BooleanProperty.create("part");
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    protected static final VoxelShape FLAT = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D);

    /** Original {@code BlockDummyable.safeRem}. */
    private static boolean removing;

    protected final RailVisual visual;

    protected RailDummyBlock(Properties properties, RailVisual visual) {
        super(properties);
        this.visual = visual;
        registerDefaultState(stateDefinition.any().setValue(PART, Boolean.FALSE).setValue(FACING, Direction.NORTH));
    }

    public RailVisual visual() {
        return visual;
    }

    /** Original {@code getDimensions()}: {up, down, north, south, west, east}. */
    protected abstract int[] dimensions();

    /** Original {@code getOffset()}: displacement of the core from the placed block. */
    protected abstract int placementOffset();

    protected boolean supportsSwitch() {
        return false;
    }

    public record DummyCell(BlockPos pos, Direction facing) { }

    public static Direction orientationForYaw(float yaw) {
        int i = Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
        return switch (i) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            default -> Direction.WEST;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide || !(placer instanceof Player player)) return;
        Direction dir = orientationForYaw(player.getYRot());
        int offset = placementOffset();
        BlockPos core = pos.relative(dir.getOpposite(), offset);
        setGuarded(level, pos, Blocks.AIR.defaultBlockState());
        if (!checkRequirement(level, pos, dir, offset)) {
            if (!player.getAbilities().instabuild) {
                ItemStack refund = new ItemStack(this);
                if (!player.getInventory().add(refund)) player.drop(refund, false);
            }
            return;
        }
        level.setBlock(core, defaultBlockState().setValue(PART, Boolean.FALSE).setValue(FACING, dir), 3);
        for (DummyCell cell : fillCells(level, pos, core, dir)) {
            level.setBlock(cell.pos(), defaultBlockState().setValue(PART, Boolean.TRUE).setValue(FACING, cell.facing()), 3);
        }
    }

    /** Original {@code fillSpace(world, x, y, z, dir, o)} with x/y/z = placed block and core already known. */
    protected List<DummyCell> fillCells(Level level, BlockPos placed, BlockPos core, Direction dir) {
        int[] rot = RailMath.rotate(dimensions(), dir);
        List<DummyCell> cells = new ArrayList<>();
        for (int a = core.getX() - rot[4]; a <= core.getX() + rot[5]; a++) {
            for (int b = core.getY() - rot[1]; b <= core.getY() + rot[0]; b++) {
                for (int c = core.getZ() - rot[2]; c <= core.getZ() + rot[3]; c++) {
                    if (a == core.getX() && b == core.getY() && c == core.getZ()) continue;
                    Direction meta;
                    if (b < core.getY()) meta = Direction.DOWN;
                    else if (b > core.getY()) meta = Direction.UP;
                    else if (a < core.getX()) meta = Direction.WEST;
                    else if (a > core.getX()) meta = Direction.EAST;
                    else if (c < core.getZ()) meta = Direction.NORTH;
                    else meta = Direction.SOUTH;
                    cells.add(new DummyCell(new BlockPos(a, b, c), meta));
                    if (cells.size() > 2000) return cells;
                }
            }
        }
        return cells;
    }

    protected boolean checkRequirement(Level level, BlockPos placed, Direction dir, int offset) {
        BlockPos core = placed.relative(dir.getOpposite(), offset);
        return checkBox(level, core, dimensions(), placed, dir);
    }

    /** Port of {@code MultiblockHandlerXR.checkSpace}. */
    protected static boolean checkBox(Level level, BlockPos core, int[] dims, BlockPos placed, Direction dir) {
        int[] rot = RailMath.rotate(dims, dir);
        int count = 0;
        for (int a = core.getX() - rot[4]; a <= core.getX() + rot[5]; a++) {
            for (int b = core.getY() - rot[1]; b <= core.getY() + rot[0]; b++) {
                for (int c = core.getZ() - rot[2]; c <= core.getZ() + rot[3]; c++) {
                    if (a == placed.getX() && b == placed.getY() && c == placed.getZ()) continue;
                    if (!level.getBlockState(new BlockPos(a, b, c)).canBeReplaced()) return false;
                    if (++count > 2000) return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !removing && state.getBlock() != newState.getBlock()) {
            BlockPos core = findCore(level, pos, state);
            if (core != null) {
                BlockState coreState = core.equals(pos) ? state : level.getBlockState(core);
                if (coreState.getBlock() == this) {
                    Direction dir = coreState.getValue(FACING);
                    BlockPos placed = core.relative(dir, placementOffset());
                    for (DummyCell cell : fillCells(level, placed, core, dir)) removeIfSame(level, cell.pos(), pos);
                    removeIfSame(level, core, pos);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private void removeIfSame(Level level, BlockPos target, BlockPos except) {
        if (target.equals(except) || level.getBlockState(target).getBlock() != this) return;
        setGuarded(level, target, Blocks.AIR.defaultBlockState());
    }

    private static void setGuarded(Level level, BlockPos pos, BlockState state) {
        boolean previous = removing;
        removing = true;
        try {
            level.setBlock(pos, state, 3);
        } finally {
            removing = previous;
        }
    }

    /** Walks the original dummy metadata chain (opposite of the stored outward direction) back to the core. */
    @Nullable
    public BlockPos findCore(BlockGetter level, BlockPos pos) {
        return findCore(level, pos, level.getBlockState(pos));
    }

    /** Uses the supplied state for the starting cell (needed from onRemove, where the cell is already replaced). */
    @Nullable
    public BlockPos findCore(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getBlock() != this) return null;
        if (!state.getValue(PART)) return pos;
        Set<BlockPos> visited = new HashSet<>();
        BlockPos current = pos;
        while (state.getBlock() == this) {
            if (!state.getValue(PART)) return current;
            if (!visited.add(current)) return null;
            current = current.relative(state.getValue(FACING).getOpposite());
            state = level.getBlockState(current);
        }
        return null;
    }

    protected boolean shouldRender(BlockState state) {
        return !state.getValue(PART) || visual.rendersParts;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return shouldRender(state) ? new RailCoreBlockEntity(pos, state) : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!supportsSwitch()) return InteractionResult.PASS;
        // Original RailStandardSwitch/Flipped: holding ModItems.train returns false (train placement wins).
        if (player.getItemInHand(hand).getItem() instanceof ItemTrain) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = findCore(level, pos);
        if (core != null && level.getBlockEntity(core) instanceof RailCoreBlockEntity be) {
            be.toggleSwitch();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeAt(state, level, pos);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeAt(state, level, pos);
    }

    protected VoxelShape shapeAt(BlockState state, BlockGetter level, BlockPos pos) {
        return FLAT;
    }

    protected abstract RailVec3 snapAndMove(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, IRailNTM.RailContext info, IRailNTM.MoveContext context);

    @Override
    public RailVec3 getSnappingPos(Level world, BlockPos pos, double trainX, double trainY, double trainZ) {
        return snapAndMove(world, pos, trainX, trainY, trainZ, 0.0D, 0.0D, 0.0D, 0.0D,
                new RailContext(), new MoveContext(RailCheckType.OTHER, 0.0D));
    }

    @Override
    public RailVec3 getTravelLocation(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, RailContext info, MoveContext context) {
        return snapAndMove(world, pos, trainX, trainY, trainZ, motionX, motionY, motionZ, speed, info, context);
    }
}
