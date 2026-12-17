package com.hbm.port.machine.zirnox;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Port of {@code com.hbm.blocks.machine.ReactorZirnox}: one registered block with invisible
 * dummy parts, dimensions {1, 0, 2, 2, 2, 2} and placement offset 2, hardness 5, resistance 100,
 * {@code block_steel} texture and the original five port cells.
 *
 * <p>The original {@code getAllDimensions} extras are represented directly by
 * {@link ZirnoxLayout#occupiedPositions}: a 3 x 3 tower from y+2 to y+4 and one three-high arm at
 * each lateral side. The machine's TESR ({@code zirnox.obj}) is out of scope, so the in-world
 * appearance is the static {@code block_steel} core cube and the invisible shell, like the other
 * ported multiblocks.</p>
 */
public class ZirnoxBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public ZirnoxBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = ZirnoxLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!ZirnoxLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ZirnoxEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ZirnoxRegistration.MACHINE_ZIRNOX_ENTITY.get(), ZirnoxEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = ZirnoxLayout.coreFromAnchor(pos, facing);
        // The item was used on the base layer two blocks in front of the core; move the core block
        // there and fill the remaining 82 cells with invisible parts.
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
        updateRedstone(level, core);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : ZirnoxLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = ZirnoxRegistration.MACHINE_ZIRNOX_PART.get().defaultBlockState()
                    .setValue(ZirnoxPartBlock.DX, pos.getX() - core.getX() + ZirnoxLayout.RADIUS)
                    .setValue(ZirnoxPartBlock.DY, pos.getY() - core.getY())
                    .setValue(ZirnoxPartBlock.DZ, pos.getZ() - core.getZ() + ZirnoxLayout.RADIUS)
                    .setValue(ZirnoxPartBlock.PORT, ZirnoxLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide) com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ZirnoxEntity zirnox) player.openMenu(zirnox);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof ZirnoxEntity zirnox) Containers.dropContents(level, pos, zirnox);
                dismantle(level, pos, false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part belonging to the core. The 5 x 5 x 5 scan covers the base, the tower and
     * both arms, so it does not need the facing (which may already be gone when a core is
     * replaced). The guard keeps the nested core removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(ZirnoxRegistration.MACHINE_ZIRNOX.get())) level.destroyBlock(core, true);
            for (int dx = -ZirnoxLayout.RADIUS; dx <= ZirnoxLayout.RADIUS; dx++) {
                for (int dy = 0; dy <= ZirnoxLayout.HEIGHT; dy++) {
                    for (int dz = -ZirnoxLayout.RADIUS; dz <= ZirnoxLayout.RADIUS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(ZirnoxRegistration.MACHINE_ZIRNOX_PART.get())
                                && ZirnoxPartBlock.core(pos, partState).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, neighbor, fromPos, moving);
        if (!level.isClientSide) updateRedstone(level, pos);
    }

    /** {@code ReactorZirnox.onNeighborBlockChange}: scan the surface of the 5 x 5 x 5 volume. */
    public static void updateRedstone(Level level, BlockPos core) {
        if (!level.hasChunkAt(core)) return;
        boolean powered = false;
        for (int dx = -ZirnoxLayout.RADIUS; dx <= ZirnoxLayout.RADIUS && !powered; dx++) {
            for (int dy = 0; dy <= ZirnoxLayout.HEIGHT && !powered; dy++) {
                for (int dz = -ZirnoxLayout.RADIUS; dz <= ZirnoxLayout.RADIUS && !powered; dz++) {
                    if (dx == -ZirnoxLayout.RADIUS || dx == ZirnoxLayout.RADIUS
                            || dy == 0 || dy == ZirnoxLayout.HEIGHT
                            || dz == -ZirnoxLayout.RADIUS || dz == ZirnoxLayout.RADIUS) {
                        if (level.hasNeighborSignal(core.offset(dx, dy, dz))) powered = true;
                    }
                }
            }
        }
        if (level.getBlockEntity(core) instanceof ZirnoxEntity zirnox) zirnox.setRedstonePowered(powered);
    }
}
