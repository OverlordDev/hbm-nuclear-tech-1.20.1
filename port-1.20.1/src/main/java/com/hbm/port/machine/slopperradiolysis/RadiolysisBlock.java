package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.entity.mob2.Mob2Hooks;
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
 * Port of {@code com.hbm.blocks.machine.MachineRadiolysis}: a dummyable 3 x 3 x 3 multiblock with
 * the original dimensions {@code {2, 0, 1, 1, 1, 1}}, offset 0, hardness 10, resistance 10 and the
 * {@code block_steel_machine} texture. The four core-level side cells are the original
 * {@code makeExtra} ports and carry inventory/power/fluid proxies.
 *
 * <p>The original {@code BossSpawnHandler.markFBI(player)} call is not ported because neither the
 * boss spawn handler nor the FBI marker exists in this port.</p>
 */
public class RadiolysisBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 1, 1, 1, 1}} with {@code getOffset() 0}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 1, 1, 1, 1}, 0);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return SlopperRadiolysisRegistration.RADIOLYSIS_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public RadiolysisBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos core = context.getClickedPos();
        if (!RadiolysisLayout.canPlace(context.getLevel(), core)) return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadiolysisEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, SlopperRadiolysisRegistration.RADIOLYSIS_ENTITY.get(),
                        RadiolysisEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (!level.isClientSide) createParts(level, pos);
    }

    /** Fills the rest of the original {@code fillSpace} cube around the core. */
    static void createParts(Level level, BlockPos core) {
        Set<BlockPos> ports = new HashSet<>(RadiolysisLayout.portPositions(core));
        for (BlockPos pos : RadiolysisLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = SlopperRadiolysisRegistration.RADIOLYSIS_PART.get().defaultBlockState()
                    .setValue(RadiolysisPartBlock.DX, pos.getX() - core.getX() + RadiolysisLayout.RADIUS)
                    .setValue(RadiolysisPartBlock.DY, pos.getY() - core.getY())
                    .setValue(RadiolysisPartBlock.DZ, pos.getZ() - core.getZ() + RadiolysisLayout.RADIUS)
                    .setValue(RadiolysisPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code onBlockActivated}: the original refuses to open while the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        Mob2Hooks.markFBI(player);
        if (level.getBlockEntity(core) instanceof RadiolysisEntity radiolysis && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, radiolysis, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (state.is(SlopperRadiolysisRegistration.RADIOLYSIS.get())
                        && level.getBlockEntity(pos) instanceof RadiolysisEntity radiolysis) {
                    Containers.dropContents(level, pos, radiolysis);
                }
                dismantle(level, pos, false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every part and then the core; see {@link OreSlopperBlock#dismantle}. */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.is(SlopperRadiolysisRegistration.RADIOLYSIS.get())) {
                for (BlockPos pos : RadiolysisLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(SlopperRadiolysisRegistration.RADIOLYSIS_PART.get())
                            && RadiolysisPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(SlopperRadiolysisRegistration.RADIOLYSIS.get())) {
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(SlopperRadiolysisRegistration.RADIOLYSIS.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
