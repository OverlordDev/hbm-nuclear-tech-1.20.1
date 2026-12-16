package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachinePyroOven}: a dummyable multiblock with dimensions
 * {@code {2, 0, 3, 3, 2, 2}}, placement offset 3, hardness 5, resistance 10 and the
 * {@code block_steel} texture of {@code ModBlocks.machine_pyrooven}.
 *
 * <p>Every dummy cell is invisible, exactly like the original {@code BlockDummyable}; the six
 * {@code makeExtra} port cells get a {@link PyroOvenPartEntity}, the other 98 shells do not. The
 * textures, TESR, audio loop and jet particles of the original are not ported; see
 * {@code merge/pyrocoker/NOTES.md}.</p>
 */
public class PyroOvenBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 3, 3, 2, 2}} with {@code getOffset() 3}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 3, 3, 2, 2}, 3);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return PyroCokerRegistration.MACHINE_PYROOVEN_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public PyroOvenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = PyroOvenLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!PyroOvenLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PyroOvenEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, PyroCokerRegistration.MACHINE_PYROOVEN_ENTITY.get(), PyroOvenEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = PyroOvenLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, state.getValue(FACING));
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : PyroOvenLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + PyroOvenLayout.RADIUS_Z;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + PyroOvenLayout.RADIUS_Z;
            BlockState part = PyroCokerRegistration.MACHINE_PYROOVEN_PART.get().defaultBlockState()
                    .setValue(PyroOvenPartBlock.DX, dx)
                    .setValue(PyroOvenPartBlock.DY, dy)
                    .setValue(PyroOvenPartBlock.DZ, dz)
                    .setValue(PyroOvenPartBlock.PORT, PyroOvenLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the machine menu unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof PyroOvenEntity oven && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, oven, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot and contents, while a broken core removes only its shells
     * because the core loot is already being produced by the break itself.
     *
     * <p>{@code knownCoreState} is the state passed to {@code onRemove}: 1.20 replaces the block
     * before {@code onRemove} runs, so reading it back would see air.</p>
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            // Shell-initiated dismantles pass no known core state; the core cell may already
            // be gone (explosion), but the shells still belong to this core - scan the max
            // bounding box instead of a facing-rotated footprint (dummyable2).
            if (knownCoreState == null || coreState.is(PyroCokerRegistration.MACHINE_PYROOVEN.get())) {
                for (int y = 0; y <= PyroOvenLayout.HEIGHT; y++) {
                    for (int x = -PyroOvenLayout.RADIUS_Z; x <= PyroOvenLayout.RADIUS_Z; x++) {
                        for (int z = -PyroOvenLayout.RADIUS_Z; z <= PyroOvenLayout.RADIUS_Z; z++) {
                            BlockPos pos = core.offset(x, y, z);
                            if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                            BlockState partState = level.getBlockState(pos);
                            if (partState.is(PyroCokerRegistration.MACHINE_PYROOVEN_PART.get())
                                    && PyroOvenPartBlock.core(pos, partState).equals(core)) {
                                level.removeBlock(pos, false);
                            }
                        }
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(PyroCokerRegistration.MACHINE_PYROOVEN.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof PyroOvenEntity oven) Containers.dropContents(level, core, oven);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(PyroCokerRegistration.MACHINE_PYROOVEN.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
