package com.hbm.port.missile.assembly;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.bomb.LaunchTable}: material iron, hardness 5, resistance 10, the
 * original 9 x 9 deck at the block's own y level, the original obstruction test and the original
 * launch-rail clearing column.
 *
 * <p>The original metadata {@code 0/2/1/3} is the {@code floor(yaw * 4 / 360 + 0.5) & 3} value;
 * the port keeps the same four rotations as a horizontal {@link #FACING}, where the front is the
 * side of the cleared column:</p>
 * <ul>
 *   <li>{@code d = 0} → east, column at {@code x + 3}, ports along X, plates along Z;</li>
 *   <li>{@code d = 1} → south, column at {@code z + 3}, plates along X, ports along Z;</li>
 *   <li>{@code d = 2} → west, column at {@code x - 3}, ports along X, plates along Z;</li>
 *   <li>{@code d = 3} → north, column at {@code z - 3}, plates along X, ports along Z.</li>
 * </ul>
 *
 * <p>Deviations, all listed in {@code merge/launchtable/NOTES.md}: the original custom renderer
 * (the launch scaffold tower) is replaced by a cube model using the original {@code launch_table}
 * texture; the original dummy blocks were separate {@code dummy_plate_launch_table} and
 * {@code dummy_port_launch_table} blocks with a {@code TileEntityDummy}, the port uses one
 * {@link LaunchTablePartBlock} that stores the footprint index, forwards right clicks to the core
 * and destroys the core when a part is broken, exactly like {@code DummyOldBase}. The original
 * {@code IBomb.explode} detonator hook is not ported because the port has no detonator block API in
 * this slice; the redstone path is unchanged.</p>
 */
public class LaunchTableBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** {@code for(int i = -4; i <= 4; i++)}: the original 9 x 9 deck. */
    public static final int RANGE = 4;
    /** 81 deck cells minus the core. */
    public static final int PART_COUNT = 80;
    /** {@code for(int i = 1; i < 12; i++)}: the original 11 cleared cells above the rail. */
    public static final int CLEAR_HEIGHT = 11;
    private static final int SIDE = RANGE * 2 + 1;

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public LaunchTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.EAST));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LaunchTableEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, LaunchTableRegistration.LAUNCH_TABLE_ENTITY.get(), LaunchTableEntity::serverTick);
    }

    /** Original {@code onBlockPlacedBy} yaw mapping: {@code floor(yaw * 4 / 360 + 0.5) & 3}. */
    public static int rotation(double yaw) {
        return Mth.floor(yaw * 4.0D / 360.0D + 0.5D) & 3;
    }

    public static Direction facingFor(int d) {
        return switch (d & 3) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    public static int rotationFor(Direction facing) {
        return switch (facing) {
            case EAST -> 0;
            case SOUTH -> 1;
            case WEST -> 2;
            default -> 3;
        };
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        LivingEntity placer = context.getPlayer();
        double yaw = placer == null ? 0D : placer.getYRot();
        return defaultBlockState().setValue(FACING, facingFor(rotation(yaw)));
    }

    /**
     * Original {@code placeDummy} fan-out. The original only tested the four quadrants
     * ({@code if(l != 0 && k != 0)}) for obstruction and overwrote the two arms unconditionally.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos core, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dz = -RANGE; dz <= RANGE; dz++) {
                if (dx == 0 || dz == 0) continue;
                if (!level.getBlockState(core.offset(dx, 0, dz)).canBeReplaced()) {
                    level.destroyBlock(core, true);
                    return;
                }
            }
        }
        createParts(level, core);
        clearRail(level, core, rotationFor(state.getValue(FACING)));
    }

    /** The original 11-block air column at the rail position of the given rotation. */
    public static void clearRail(Level level, BlockPos core, int d) {
        BlockPos rail = switch (d & 3) {
            case 0 -> core.offset(3, 0, 0);
            case 1 -> core.offset(0, 0, 3);
            case 2 -> core.offset(-3, 0, 0);
            default -> core.offset(0, 0, -3);
        };
        for (int i = 1; i <= CLEAR_HEIGHT; i++) level.setBlockAndUpdate(rail.above(i), Blocks.AIR.defaultBlockState());
    }

    public static void createParts(Level level, BlockPos core) {
        for (int index = 0; index < SIDE * SIDE; index++) {
            if (index == coreIndex()) continue;
            BlockPos part = partPos(core, index);
            level.setBlock(part, LaunchTableRegistration.LAUNCH_TABLE_PART.get().defaultBlockState()
                    .setValue(LaunchTablePartBlock.PART, index), 3);
        }
    }

    public static int coreIndex() {
        return (RANGE * SIDE) + RANGE;
    }

    public static int partIndex(int dx, int dz) {
        return (dx + RANGE) * SIDE + (dz + RANGE);
    }

    public static BlockPos partPos(BlockPos core, int index) {
        return core.offset(index / SIDE - RANGE, 0, index % SIDE - RANGE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchTableEntity table) player.openMenu(table);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Original {@code breakBlock}: the eight slots drop with their stacks and NBT intact. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchTableEntity table) {
                Containers.dropContents(level, pos, table);
            }
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes the 80 deck parts of a core, optionally destroying the core first. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(LaunchTableRegistration.LAUNCH_TABLE.get())) level.destroyBlock(core, true);
            for (int index = 0; index < PART_COUNT + 1; index++) {
                if (index == coreIndex()) continue;
                BlockPos pos = partPos(core, index);
                if (!level.hasChunkAt(pos)) continue;
                if (level.getBlockState(pos).is(LaunchTableRegistration.LAUNCH_TABLE_PART.get())) level.removeBlock(pos, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
