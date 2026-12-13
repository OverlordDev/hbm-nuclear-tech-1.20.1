package com.hbm.port.machine.fusion;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code MachineFusionTorus}, the controller of the 15 x 15 x 5 vessel.
 *
 * <p>The original is a {@code BlockDummyable}: placing it validates the whole layout with
 * {@code checkRequirement} (every layout cell must be replaceable) and {@code fillSpace} turns
 * every layout cell into a dummy of the same block; the controller itself sits at
 * {@code (0, 0, 0)} relative to the layout centre and is the only cell that keeps a functional
 * tile entity. The port keeps that rule with a hidden {@code fusion_torus_part} block that
 * carries the relative offsets, like {@code machine_zirnox_part} and {@code pwr_block} do.</p>
 *
 * <p>The {@code struct_torus_core} path is the original survival path: a controller core placed
 * inside a completed {@code fusion_component} shell converts the components into the assembled
 * vessel once every layout cell matches its component metadata (see
 * {@link FusionStructCoreEntity}).</p>
 */
public class FusionTorusBlock extends BaseEntityBlock {
    private static final Set<BlockPos> DISMANTLING = ConcurrentHashMap.newKeySet();

    public FusionTorusBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return canPlace(context.getLevel(), context.getClickedPos()) ? defaultBlockState() : null;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FusionTorusEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FusionRegistration.FUSION_TORUS_ENTITY.get(), FusionTorusEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) buildShell(level, pos);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FusionTorusEntity torus) player.openMenu(torus);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof FusionTorusEntity torus) {
                    net.minecraft.world.Containers.dropContents(level, pos, torus);
                }
                dismantle(level, pos, false);
                removeNodes(level, pos);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /// ASSEMBLY ///

    /** {@code MachineFusionTorus.checkRequirement}: every layout cell except the core is free. */
    public static boolean canPlace(Level level, BlockPos core) {
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (FusionLayout.isCoreCell(dx, dy, dz)) continue;
                    if (FusionLayout.at(dx, dy, dz) == 0) continue;
                    BlockPos pos = core.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos)) return false;
                    if (!level.getBlockState(pos).canBeReplaced()) return false;
                }
            }
        }
        return true;
    }

    /** {@code MachineFusionTorus.fillSpace}: convert the free layout volume into vessel parts. */
    public static void buildShell(Level level, BlockPos core) {
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (FusionLayout.isCoreCell(dx, dy, dz)) continue;
                    int variant = FusionLayout.at(dx, dy, dz);
                    if (variant == 0) continue;
                    BlockState part = FusionRegistration.FUSION_TORUS_PART.get().defaultBlockState()
                            .setValue(FusionTorusPartBlock.DX, dx + FusionLayout.RADIUS)
                            .setValue(FusionTorusPartBlock.DY, dy)
                            .setValue(FusionTorusPartBlock.DZ, dz + FusionLayout.RADIUS)
                            .setValue(FusionTorusPartBlock.VARIANT, variant - 1)
                            .setValue(FusionTorusPartBlock.PORT, FusionLayout.isPort(dx, dy, dz));
                    level.setBlock(core.offset(dx, dy, dz), part, Block.UPDATE_ALL);
                }
            }
        }
    }

    /** The original {@code TileEntityFusionTorusStruct.updateEntity} conversion. */
    public static boolean assembleFromComponents(Level level, BlockPos core) {
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (FusionLayout.isCoreCell(dx, dy, dz)) continue;
                    int variant = FusionLayout.at(dx, dy, dz);
                    if (variant == 0) continue;
                    BlockState state = level.getBlockState(core.offset(dx, dy, dz));
                    if (!state.is(FusionRegistration.FUSION_COMPONENT.get())) return false;
                    if (state.getValue(FusionComponentBlock.VARIANT) != variant) return false;
                }
            }
        }

        level.setBlock(core, FusionRegistration.FUSION_TORUS.get().defaultBlockState(), Block.UPDATE_ALL);
        buildShell(level, core);
        return true;
    }

    /**
     * Removes every part that belongs to {@code core}. With {@code destroyCore} the controller is
     * destroyed with drops, which is the original behaviour when any dummy block is broken.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        if (!DISMANTLING.add(core)) return;
        try {
            if (destroyCore && level.getBlockState(core).is(FusionRegistration.FUSION_TORUS.get())) {
                level.destroyBlock(core, true);
            }
            for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
                for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                    for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState state = level.getBlockState(pos);
                        if (state.is(FusionRegistration.FUSION_TORUS_PART.get())
                                && FusionTorusPartBlock.core(pos, state).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
        } finally {
            DISMANTLING.remove(core);
        }
    }

    /** The original {@code TileEntityFusionTorus.getPorts} positions, relative to the core. */
    public static BlockPos portPos(BlockPos core, int index) {
        int[] port = FusionLayout.PORTS[index];
        return core.offset(port[0], port[1], port[2]);
    }

    /** The original four network node positions at {@code y + 2}. */
    public static BlockPos nodePos(BlockPos core, Direction side) {
        return FusionLayout.nodePos(core, side);
    }

    /** Called by the part block when a part is broken or replaced. */
    static void partRemoved(Level level, BlockPos core) {
        if (!level.isClientSide) dismantle(level, core, true);
    }

    /** Removes the four klystron and plasma nodes of a controller from the slice network. */
    public static void removeNodes(Level level, BlockPos core) {
        if (!(level instanceof ServerLevel server)) return;
        for (Direction side : FusionLayout.NODE_SIDES) {
            BlockPos node = FusionLayout.nodePos(core, side);
            FusionNodes.remove(server, FusionNodes.Kind.KLYSTRON, node);
            FusionNodes.remove(server, FusionNodes.Kind.PLASMA, node);
        }
    }
}
