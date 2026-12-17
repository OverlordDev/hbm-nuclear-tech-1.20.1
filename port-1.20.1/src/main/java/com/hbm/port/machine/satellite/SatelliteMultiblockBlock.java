package com.hbm.port.machine.satellite;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
 * The three dummyable machines of the slice, ported from {@code BlockDummyable} subclasses:
 *
 * <ul>
 *   <li>{@link Shape#RADAR_LARGE}: {@code MachineRadarLarge.getDimensions()} {@code {4,0,1,1,1,1}}
 *       with placement offset 1, i.e. a 3 x 3 x 5 tower around the bottom-centre core, and the four
 *       {@code getAllPorts} cells (the core's horizontal neighbours);</li>
 *   <li>{@link Shape#DOCK}: {@code MachineSatDock.getDimensions()} {@code {0,0,1,1,1,1}} with
 *       offset 1, i.e. a 3 x 3 x 1 pad;</li>
 *   <li>{@link Shape#SCREEN}: {@code MachineRadarScreen.getDimensions()} {@code {1,0,0,0,1,0}} with
 *       offset 0, i.e. a 2 x 2 x 1 screen whose core is the cell the item is used on.</li>
 * </ul>
 *
 * <p>Hardness 5, resistance 10 and material iron are the {@code ModBlocks} values; the textures are
 * the original block_steel / sat_dock / block_steel. The core keeps its own state so it can open
 * its GUI; every other cell is an invisible {@link SatellitePartBlock}.</p>
 *
 * <p>Migrated to the shared dummyable layer in {@code dummyable3}: each shape carries its exact
 * original {@link MultiblockShape} (the screen's side cell now follows the rotated
 * {@code getDimensions()} - clockwise of the facing - instead of the previous counter-clockwise
 * shortcut), shells resolve their core from block state, and proxy entities exist only where
 * the originals created them.</p>
 */
public class SatelliteMultiblockBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
    /** Set while {@link #createParts} replaces cells, so the replaced core does not dismantle them. */
    private static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public enum Shape {
        /** {@code MachineRadarLarge}: {4,0,1,1,1,1}, offset 1. */
        RADAR_LARGE(1, 4, 1, 1, new MultiblockShape(new int[]{4, 0, 1, 1, 1, 1}, 1)),
        /** {@code MachineRadarScreen}: {1,0,0,0,1,0}, offset 0. */
        SCREEN(0, 1, 0, 0, new MultiblockShape(new int[]{1, 0, 0, 0, 1, 0}, 0)),
        /** {@code MachineSatDock}: {0,0,1,1,1,1}, offset 1. */
        DOCK(1, 0, 1, 1, new MultiblockShape(new int[]{0, 0, 1, 1, 1, 1}, 1));

        public final int radiusX;
        public final int height;
        public final int radiusZ;
        public final int offset;
        /** The exact original dummyable geometry of this shape. */
        public final MultiblockShape multiblock;

        Shape(int radiusX, int height, int radiusZ, int offset, MultiblockShape multiblock) {
            this.radiusX = radiusX;
            this.height = height;
            this.radiusZ = radiusZ;
            this.offset = offset;
            this.multiblock = multiblock;
        }

        public BlockEntity create(BlockPos pos, BlockState state) {
            return switch (this) {
                case RADAR_LARGE -> new RadarLargeEntity(pos, state);
                case SCREEN -> new RadarScreenEntity(pos, state);
                case DOCK -> new SatDockEntity(pos, state);
            };
        }
    }

    private final Shape shape;

    public SatelliteMultiblockBlock(Properties properties, Shape shape) {
        super(properties.noOcclusion());
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** The slice shape kind; {@link #shape()} is the {@link IMultiblock} geometry. */
    public Shape kind() { return this.shape; }

    @Override public MultiblockShape shape() { return this.shape.multiblock; }
    @Override public Block dummyBlock() { return SatelliteRegistration.SATELLITE_PART.get(); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.shape.create(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return switch (this.shape) {
            case RADAR_LARGE -> createTickerHelper(type, SatelliteRegistration.RADAR_LARGE_ENTITY.get(), RadarLargeEntity::serverTick);
            case SCREEN -> createTickerHelper(type, SatelliteRegistration.RADAR_SCREEN_ENTITY.get(), RadarScreenEntity::serverTick);
            case DOCK -> createTickerHelper(type, SatelliteRegistration.SAT_DOCK_ENTITY.get(), SatDockEntity::serverTick);
        };
    }

    /** {@code BlockDummyable.onBlockPlacedBy}: the core sits {@code offset} cells behind the anchor. */
    public static BlockPos coreFromAnchor(BlockPos anchor, Direction facing, Shape shape) {
        return shape.offset == 0 ? anchor : anchor.relative(facing.getOpposite());
    }

    /** Every cell of the footprint, core included, following the rotated original dimensions. */
    public static List<BlockPos> occupiedPositions(BlockPos core, Direction facing, Shape shape) {
        return shape.multiblock.occupiedPositions(core, facing);
    }

    /** {@code getAllPorts}: the large radar's four horizontal neighbours; the other shapes have none. */
    public static boolean isPort(BlockPos core, BlockPos pos, Shape shape) {
        if (shape != Shape.RADAR_LARGE) return false;
        if (pos.getY() != core.getY()) return false;
        return Math.abs(pos.getX() - core.getX()) + Math.abs(pos.getZ() - core.getZ()) == 1;
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        BlockPos core = coreFromAnchor(anchor, facing, this.shape);
        Level level = context.getLevel();
        for (BlockPos pos : occupiedPositions(core, facing, this.shape)) {
            if (pos.equals(anchor)) continue;
            if (!level.getBlockState(pos).canBeReplaced()) return null;
        }
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos anchor, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = coreFromAnchor(anchor, facing, this.shape);
        if (!core.equals(anchor)) level.setBlock(core, state, 3);
        createParts(level, core, facing, this.shape);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    public static void createParts(Level level, BlockPos core, Direction facing, Shape shape) {
        BUILDING.set(Boolean.TRUE);
        try {
            for (BlockPos pos : occupiedPositions(core, facing, shape)) {
                if (pos.equals(core)) continue;
                BlockPos offset = pos.subtract(core);
                level.setBlock(pos, SatelliteRegistration.SATELLITE_PART.get().defaultBlockState()
                        .setValue(SatellitePartBlock.DX, offset.getX() + 2)
                        .setValue(SatellitePartBlock.DY, offset.getY())
                        .setValue(SatellitePartBlock.DZ, offset.getZ() + 2)
                        .setValue(SatellitePartBlock.SHAPE, shape.ordinal()), 3);
            }
        } finally {
            BUILDING.set(Boolean.FALSE);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof RadarScreenEntity screen) {
            RadarEntity radar = screen.linkedRadar();
            if (radar == null) return InteractionResult.PASS;
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, radar, radar.getBlockPos());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (entity instanceof RadarEntity radar) {
            if (pos.getY() < RadarEntity.RADAR_ALTITUDE) {
                if (level.isClientSide) player.displayClientMessage(
                        Component.literal("[Radar] Error: Radar altitude not sufficient.").withStyle(ChatFormatting.RED), false);
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide && !player.isShiftKeyDown() && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, radar, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (entity instanceof SatDockEntity dock) {
            if (!level.isClientSide && !player.isShiftKeyDown() && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, dock, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public boolean isSignalSource(BlockState state) { return this.shape == Shape.RADAR_LARGE; }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (this.shape != Shape.RADAR_LARGE) return 0;
        return level.getBlockEntity(pos) instanceof RadarEntity radar ? radar.getRedPower() : 0;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof SatDockEntity dock) Containers.dropContents(level, pos, dock);
                if (!BUILDING.get()) dismantle(level, pos, false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every shell cell and, when asked, the core with its drops. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.getBlock() instanceof SatelliteMultiblockBlock block) {
                Direction facing = coreState.getValue(FACING);
                for (BlockPos pos : occupiedPositions(core, facing, block.shape)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    if (level.getBlockState(pos).is(SatelliteRegistration.SATELLITE_PART.get())) level.removeBlock(pos, false);
                }
                if (destroyCore && level.getBlockState(core).is(block)) {
                    if (level.getBlockEntity(core) instanceof SatDockEntity dock) Containers.dropContents(level, core, dock);
                    level.destroyBlock(core, true);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
