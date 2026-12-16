package com.hbm.port.machine.slopperradiolysis;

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
 * Port of {@code com.hbm.blocks.machine.MachineOreSlopper}: a dummyable multiblock with the
 * original dimensions {@code {3, 0, 3, 3, 1, 1}}, placement offset 3, hardness 5, resistance 10
 * and the {@code block_steel} texture. The core transforms the clicked block into the far face of
 * the 7 x 3 x 4 structure; every other cell becomes an invisible part, and the eight original
 * {@code makeExtra} cells additionally carry an inventory/power/fluid proxy entity.
 *
 * <p>The original per-block bounding boxes, the TESR and the moving-bucket animation are not
 * ported; the core renders the steel texture as a normal cube, like the other machine slices.</p>
 */
public class OreSlopperBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {3, 0, 3, 3, 1, 1}} with {@code getOffset() 3}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{3, 0, 3, 3, 1, 1}, 3);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return SlopperRadiolysisRegistration.ORE_SLOPPER_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public OreSlopperBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = OreSlopperLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!OreSlopperLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OreSlopperEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, SlopperRadiolysisRegistration.ORE_SLOPPER_ENTITY.get(),
                        OreSlopperEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = OreSlopperLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        Set<BlockPos> ports = new HashSet<>(OreSlopperLayout.portPositions(core, facing));
        for (BlockPos pos : OreSlopperLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = SlopperRadiolysisRegistration.ORE_SLOPPER_PART.get().defaultBlockState()
                    .setValue(OreSlopperPartBlock.DX, pos.getX() - core.getX() + OreSlopperPartBlock.XZ_OFFSET)
                    .setValue(OreSlopperPartBlock.DY, pos.getY() - core.getY())
                    .setValue(OreSlopperPartBlock.DZ, pos.getZ() - core.getZ() + OreSlopperPartBlock.XZ_OFFSET)
                    .setValue(OreSlopperPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the machine menu unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof OreSlopperEntity slopper && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, slopper, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (state.is(SlopperRadiolysisRegistration.ORE_SLOPPER.get())
                        && level.getBlockEntity(pos) instanceof OreSlopperEntity slopper) {
                    Containers.dropContents(level, pos, slopper);
                }
                dismantle(level, pos, false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot, while a broken core only removes the shells. The
     * {@code knownCoreState} carries the state because 1.20 replaces the block before
     * {@code onRemove} runs.
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.is(SlopperRadiolysisRegistration.ORE_SLOPPER.get())) {
                Direction facing = coreState.getValue(FACING);
                for (BlockPos pos : OreSlopperLayout.occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(SlopperRadiolysisRegistration.ORE_SLOPPER_PART.get())
                            && OreSlopperPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(SlopperRadiolysisRegistration.ORE_SLOPPER.get())) {
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(SlopperRadiolysisRegistration.ORE_SLOPPER.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
