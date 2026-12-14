package com.hbm.port.block.bomb.multi;

import com.hbm.port.block.bomb.BombBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.BombMulti} ({@code ModBlocks.bomb_multi}), the "Multi Purpose
 * Bomb": a {@code BlockContainer} with {@code Material.iron}, the declared resistance 200.0F and
 * the {@code block_steel} texture.
 *
 * <p>Original values: {@code ModBlocks} called {@code .setHardness(...)} <b>not</b> at all (unlike
 * the {@code nuke_*} blocks, which set 5.0F), so the 1.7.10 hardness field stayed at its Java
 * default 0.0F; the port keeps hardness 0.0F and resistance 200.0F. {@code Material.iron} has no
 * step sound of its own, so 1.7.10 used the default stone sound; the port uses
 * {@code SoundType.METAL} like the other iron-cased bombs of this batch. The original shape
 * ({@code setBlockBoundsBasedOnState}: {@code 8 * 0.0625F} high, full footprint) is used for both
 * the outline and the collision box, so the bomb is a half-height block you can step onto.</p>
 *
 * <p>Placement: the original {@code onBlockPlacedBy} maps
 * {@code floor(yaw * 4 / 360 + 0.5) & 3} to metadata 5/3/4/2 (east/south/west/north), the same
 * one-quarter-turn table as the {@code nuke_*} bombs; reproduced by {@link #facingForYaw(float)}
 * and the {@code facing} block state.</p>
 *
 * <p>Ignition (the original had no fuse or timer):</p>
 * <ul>
 *   <li>right-click without sneaking opens the six-slot GUI; sneaking passes;</li>
 *   <li>a redstone signal ({@code onNeighborBlockChange -> isBlockIndirectlyGettingPowered}) fires
 *       only when {@code isLoaded()} is true (TNT in slots 0, 1, 3, 4); the original's
 *       {@code onBlockDestroyedByPlayer(world, x, y, z, 1)} call is the no-op base implementation
 *       and has no port equivalent;</li>
 *   <li>the {@code IBomb} detonator path ({@link #explode}) returns {@code UNDEFINED} on the
 *       client, {@code ERROR_MISSING_COMPONENT} when not loaded and {@code DETONATED} after
 *       {@code igniteTestBomb}.</li>
 * </ul>
 *
 * <p>{@code igniteTestBomb}: reads the payload, {@code clearSlots()}, sets the block to air and runs
 * {@link BombMultiEffects#detonate}. Breaking the block drops its six slots
 * ({@code Containers.dropContents} replaces the 1.7.10 item spray); the block itself drops through
 * its self loot table. Deviation: the custom OBJ renderer ({@code getRenderType() == -1},
 * {@code RenderBombMulti} / {@code BombGeneric.obj}) is replaced by a static half-height
 * {@code block_steel} model.</p>
 */
public class BombMultiBlock extends BaseEntityBlock implements BombBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** {@code setBlockBoundsBasedOnState}: {@code 0..1, 0..8/16, 0..1}. */
    public static final VoxelShape SHAPE = Block.box(0D, 0D, 0D, 16D, 8D, 16D);

    public BombMultiBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** {@code onBlockPlacedBy}: {@code floor(yaw * 4 / 360 + 0.5) & 3} -> meta 5/3/4/2. */
    public static Direction facingForYaw(float yaw) {
        int i = Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
        return switch (i) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        return this.defaultBlockState().setValue(FACING,
                player == null ? Direction.NORTH : facingForYaw(player.getYRot()));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BombMultiEntity(pos, state);
    }

    /** {@code onBlockActivated}: non-sneaking right-click opens the GUI; sneaking passes. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BombMultiEntity bomb) {
            player.openMenu(bomb);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code onNeighborBlockChange}: a redstone signal ignites a loaded bomb immediately. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        if (level.getBlockEntity(pos) instanceof BombMultiEntity bomb && bomb.isLoaded()) {
            this.detonate(level, pos, bomb);
        }
    }

    /** {@code IBomb.explode}: DETONATED, ERROR_MISSING_COMPONENT or UNDEFINED on the client. */
    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof BombMultiEntity bomb) || !bomb.isLoaded()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        this.detonate(level, pos, bomb);
        return BombReturnCode.DETONATED;
    }

    /**
     * {@code igniteTestBomb}: the payload is read, the six slots are cleared, the block is set to
     * air (nothing drops because the slots are already empty) and the secondary effects run.
     */
    public BombMultiEffects.Detonation detonate(Level level, BlockPos pos, BombMultiEntity bomb) {
        BombMultiLogic.Payload payload = BombMultiLogic.payload(bomb);
        bomb.clearSlots();
        level.removeBlock(pos, false);
        return BombMultiEffects.detonate(level, pos.getX(), pos.getY(), pos.getZ(), payload);
    }

    /** {@code breakBlock}: the six slots drop; the block itself drops through its loot table. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof BombMultiEntity bomb) {
            Containers.dropContents(level, pos, bomb);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
