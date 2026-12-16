package com.hbm.port.machine.turbinereformer;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.List;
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
 * Port of {@code com.hbm.blocks.machine.MachineLargeTurbine}: one registered block plus invisible
 * dummy parts, dimensions {@code {1, 0, 3, 1, 1, 1}}, placement offset 1, the original
 * {@code machine_large_turbine} texture, hardness 5 and resistance 10.
 *
 * <p>The original is {@code @Deprecated} and its {@code getCreativeTab()} is {@code null}, so it
 * only exists in the creative menu through {@link TurbineReformerRegistration}'s explicit entry.
 * {@code standardOpenBehavior} opens the tile GUI unless the player sneaks; the port keeps that
 * behaviour. {@code onBlockPlacedBy} also upgrades four cells through {@code makeExtra}
 * ({@link LargeTurbineLayout#blockConnectors}); only the three cells of the tile port list carry a
 * block entity, see {@link LargeTurbineLayout}.</p>
 */
public class LargeTurbineBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {1, 0, 3, 1, 1, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{1, 0, 3, 1, 1, 1}, 1);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public LargeTurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = LargeTurbineLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!LargeTurbineLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LargeTurbineEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return createTickerHelper(type, TurbineReformerRegistration.MACHINE_LARGE_TURBINE_ENTITY.get(), LargeTurbineEntity::clientTick);
        }
        return createTickerHelper(type, TurbineReformerRegistration.MACHINE_LARGE_TURBINE_ENTITY.get(), LargeTurbineEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = LargeTurbineLayout.coreFromAnchor(pos, facing);
        // The clicked cell becomes the front-middle part; the core moves one block behind it.
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        List<BlockPos> occupied = LargeTurbineLayout.occupiedPositions(core, facing);
        for (BlockPos pos : occupied) {
            if (pos.equals(core)) continue;
            BlockState part = TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PART.get().defaultBlockState()
                    .setValue(LargeTurbinePartBlock.DX, pos.getX() - core.getX() + LargeTurbineLayout.DEPTH_BACK)
                    .setValue(LargeTurbinePartBlock.DY, pos.getY() - core.getY())
                    .setValue(LargeTurbinePartBlock.DZ, pos.getZ() - core.getZ() + LargeTurbineLayout.DEPTH_BACK)
                    .setValue(LargeTurbinePartBlock.PORT, LargeTurbineLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the tile GUI unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof LargeTurbineEntity turbine && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, turbine, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part belonging to the core. The 7 x 3 x 7 scan covers both possible long-axis
     * orientations, so it does not need the facing. The guard keeps a broken part from recursing
     * into the core removal. {@code destroyCore} is used when a shell is broken: the core is
     * destroyed with its loot and contents, while a broken core only removes its shells because the
     * core loot is already being produced by the break itself.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            for (int dx = -LargeTurbineLayout.DEPTH_BACK; dx <= LargeTurbineLayout.DEPTH_BACK; dx++) {
                for (int dy = 0; dy <= LargeTurbineLayout.HEIGHT; dy++) {
                    for (int dz = -LargeTurbineLayout.DEPTH_BACK; dz <= LargeTurbineLayout.DEPTH_BACK; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PART.get())
                                && LargeTurbinePartBlock.core(pos, partState).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
            if (destroyCore && level.getBlockState(core).is(TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof LargeTurbineEntity turbine) Containers.dropContents(level, core, turbine);
                level.destroyBlock(core, true);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
