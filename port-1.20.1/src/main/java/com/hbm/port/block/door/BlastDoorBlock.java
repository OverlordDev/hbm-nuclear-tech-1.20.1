package com.hbm.port.block.door;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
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

/**
 * Port of {@code com.hbm.blocks.machine.BlastDoor}: the seven block door column made of this core
 * plus six {@link BlastDoorPartBlock} segments ({@code ModBlocks.dummy_block_blast}).
 *
 * <p>Original values: iron, hardness 10, resistance 1,000, the {@code blast_door} texture, a full
 * cube collision, and placement of the six segments above the core; when a segment cannot be placed
 * the core is destroyed with drops ({@code world.func_147480_a(x, y, z, true)}). The metadata was
 * only a two value rotation for the TESR: 2 for the even quadrants and 3 for the odd ones, which is
 * kept as {@link #FACING} = {@code EAST} / {@code NORTH}.</p>
 *
 * <p>Right click (and the segments' right click) toggles through the block entity; redstone is
 * checked by the block entity, see {@link BlastDoorEntity#tick()}.</p>
 */
public class BlastDoorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Segments at {@code y + 1 .. y + 6}; the top one is the fixed lintel the original never removes. */
    public static final int SEGMENTS = 6;

    public BlastDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** {@code BlastDoor.onBlockPlacedBy}: {@code floor(yaw * 4 / 360 + 0.5) & 3}, even -> meta 2. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        float yaw = player == null ? context.getHorizontalDirection().toYRot() : player.getYRot();
        int quadrant = Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
        return defaultBlockState().setValue(FACING, (quadrant & 1) == 0 ? Direction.EAST : Direction.NORTH);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        for (int i = 1; i <= SEGMENTS; i++) {
            if (!placeSegment(level, pos, i, false)) {
                level.destroyBlock(pos, true);
                return;
            }
        }
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlastDoorEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, DoorRegistration.BLAST_DOOR_ENTITY.get(), BlastDoorEntity::tick);
    }

    /**
     * {@code BlastDoor.onBlockActivated}: a lock or key kit in hand returned false, a sneaking
     * player got true without a toggle, anything else toggles when {@code canAccess} allows it.
     */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof BlastDoorEntity door) {
            if (!door.isLocked() || door.canAccess(player)) door.tryToggle();
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Places one segment of the column; {@code force} mirrors {@code placeDummy(..., true)} on closing. */
    public static boolean placeSegment(Level level, BlockPos core, int index, boolean force) {
        BlockPos pos = core.above(index);
        if (!force && !level.getBlockState(pos).canBeReplaced()) return false;
        level.setBlock(pos, DoorRegistration.BLAST_DOOR_PART.get().defaultBlockState()
                .setValue(BlastDoorPartBlock.PART, index), Block.UPDATE_ALL);
        return true;
    }

    /** Removes every segment of the column without letting them destroy the core again. */
    public static void dismantle(Level level, BlockPos core) {
        for (int i = 1; i <= SEGMENTS; i++) {
            BlockPos pos = core.above(i);
            if (!level.getBlockState(pos).is(DoorRegistration.BLAST_DOOR_PART.get())) continue;
            BlastDoorPartBlock.safeBreak = true;
            try {
                level.removeBlock(pos, false);
            } finally {
                BlastDoorPartBlock.safeBreak = false;
            }
        }
    }
}
