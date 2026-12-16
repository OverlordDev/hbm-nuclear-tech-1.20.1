package com.hbm.port.machine.fusion;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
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
 *
 * <p>Migrated to the shared dummyable layer in {@code dummyable3}: the core implements
 * {@link IMultiblock} with the original bounding {@code getDimensions() {4, 0, 7, 7, 7, 7}} and
 * {@code getOffset() 7} (the sparse layout itself stays owned by {@link FusionLayout}, like the
 * multi-box unions of dummyable2), placement moves the core seven cells behind the clicked
 * anchor, and the visible variant shells implement {@code IDummyPart} with the original
 * {@code makeExtra} port cells. The layout is symmetric under 90 degree rotations, so the
 * rotated port set coincides with the authored one for every facing.</p>
 */
public class FusionTorusBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    /** Original bounding {@code getDimensions()} with {@code getOffset() 7}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{4, 0, 7, 7, 7, 7}, 7);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return FusionRegistration.FUSION_TORUS_PART.get(); }

    private static final Set<BlockPos> DISMANTLING = ConcurrentHashMap.newKeySet();
    /** Set while {@link #buildShell} replaces cells, so replaced blocks do not dismantle. */
    private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> Boolean.FALSE);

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
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = SHAPE.coreFromAnchor(context.getClickedPos(), facing);
        return canPlace(context.getLevel(), core) ? defaultBlockState() : null;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FusionTorusEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? createTickerHelper(type, FusionRegistration.FUSION_TORUS_ENTITY.get(), FusionTorusEntity::clientTick)
                : createTickerHelper(type, FusionRegistration.FUSION_TORUS_ENTITY.get(), FusionTorusEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos anchor, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = placer == null ? Direction.SOUTH : MultiblockShape.placementFacing(placer.getYRot());
        BlockPos core = SHAPE.coreFromAnchor(anchor, facing);
        boolean previous = BUILDING.get();
        BUILDING.set(Boolean.TRUE);
        try {
            if (!core.equals(anchor)) level.removeBlock(anchor, false);
            level.setBlock(core, state, 3);
        } finally {
            BUILDING.set(previous);
        }
        buildShell(level, core);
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
            if (!BUILDING.get() && !level.isClientSide) {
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
        boolean previous = BUILDING.get();
        BUILDING.set(Boolean.TRUE);
        try {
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
        } finally {
            BUILDING.set(previous);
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
