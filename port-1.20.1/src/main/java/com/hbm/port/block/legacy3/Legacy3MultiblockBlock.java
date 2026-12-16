package com.hbm.port.block.legacy3;

import com.hbm.port.machine.satellite.SatChip;
import com.hbm.port.sound.HbmSounds;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
 * Core block of the four dummyable machines: {@code machine_lpw2}, {@code machine_chungus},
 * {@code machine_satlink} and {@code machine_tracking_radar}. Values and dimensions are from
 * {@code ModBlocks} and the original block classes; the shell cells are {@link Legacy3PartBlock}.
 */
public class Legacy3MultiblockBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
    /** Set while replacing the anchor block and building parts so nested removals do not dismantle. */
    public static final ThreadLocal<Boolean> BUILDING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private final Legacy3Layout.Kind kind;

    public Legacy3MultiblockBlock(Properties properties, Legacy3Layout.Kind kind) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Legacy3Layout.Kind kind() { return this.kind; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        BlockPos core = Legacy3Layout.coreFromAnchor(this.kind, anchor, facing);
        if (!Legacy3Layout.canPlace(context.getLevel(), this.kind, core, anchor, facing)) return null;
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (this.kind) {
            case LPW2 -> new Lpw2Entity(pos, state);
            case CHUNGUS -> new ChungusEntity(pos, state);
            case SATLINK -> new SatLinkEntity(pos, state);
            case RADAR -> new TrackingRadarEntity(pos, state);
        };
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (this.kind == Legacy3Layout.Kind.LPW2) return null;
        if (this.kind == Legacy3Layout.Kind.CHUNGUS) {
            if (level.isClientSide) return null;
            return createTickerHelper(type, Legacy3Registration.CHUNGUS_ENTITY.get(), ChungusEntity::serverTick);
        }
        if (this.kind == Legacy3Layout.Kind.SATLINK) {
            return createTickerHelper(type, Legacy3Registration.SATLINK_ENTITY.get(), SatLinkEntity::tick);
        }
        return createTickerHelper(type, Legacy3Registration.RADAR_ENTITY.get(), TrackingRadarEntity::tick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos anchor, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = Legacy3Layout.coreFromAnchor(this.kind, anchor, facing);
        BUILDING.set(Boolean.TRUE);
        try {
            if (!core.equals(anchor)) {
                level.removeBlock(anchor, false);
                level.setBlock(core, state, Block.UPDATE_ALL);
            }
            createParts(level, core, facing, this.kind);
        } finally {
            BUILDING.set(Boolean.FALSE);
        }
    }

    /** Fills every occupied cell except the core with an invisible linked part. */
    public static void createParts(Level level, BlockPos core, Direction facing, Legacy3Layout.Kind kind) {
        for (BlockPos pos : Legacy3Layout.positions(kind, core, facing)) {
            if (pos.equals(core)) continue;
            level.setBlock(pos, Legacy3Registration.LEGACY3_PART.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof Legacy3PartEntity part) {
                part.setCore(core, Legacy3Layout.isPort(kind, core, facing, pos));
            }
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.handleUse(level, pos, state, player, hand, pos);
    }

    /** Shared interaction handler used by the core and by every linked part cell. */
    public InteractionResult handleUse(Level level, BlockPos core, BlockState state, Player player, InteractionHand hand, BlockPos clicked) {
        Direction facing = state.getValue(FACING);
        switch (this.kind) {
            case LPW2:
                return InteractionResult.PASS;
            case CHUNGUS: {
                if (player.isShiftKeyDown()) return InteractionResult.PASS;
                Direction turn = facing.getCounterClockWise();
                int ix = core.getX() + facing.getStepX() + turn.getStepX() * 2;
                int ix2 = core.getX() + facing.getStepX() * 2 + turn.getStepX() * 2;
                int iz = core.getZ() + facing.getStepZ() + turn.getStepZ() * 2;
                int iz2 = core.getZ() + facing.getStepZ() * 2 + turn.getStepZ() * 2;
                if ((clicked.getX() == ix || clicked.getX() == ix2) && (clicked.getZ() == iz || clicked.getZ() == iz2)
                        && clicked.getY() < core.getY() + 2) {
                    if (level.isClientSide) return InteractionResult.SUCCESS;
                    if (level.getBlockEntity(core) instanceof ChungusEntity chungus) {
                        if (!chungus.operational) {
                            HbmSounds.play(level, clicked.getX() + 0.5D, clicked.getY() + 0.5D, clicked.getZ() + 0.5D,
                                    "block.chungusLever", 1.5F, 1.0F);
                            chungus.onLeverPull();
                        } else {
                            player.displayClientMessage(Component.literal(
                                    ChatFormatting.RED + "Cannot change compressor setting while operational!"), false);
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }
            case SATLINK: {
                if (player.isShiftKeyDown()) return InteractionResult.SUCCESS;
                ItemStack held = player.getItemInHand(hand);
                if (held.getItem() instanceof SatChip) {
                    if (!level.isClientSide && level.getBlockEntity(core) instanceof SatLinkEntity link) {
                        link.freq = SatChip.frequency(held);
                        player.displayClientMessage(Component.literal("Set frequency to " + link.freq)
                                .withStyle(ChatFormatting.YELLOW), false);
                        HbmSounds.playAt(player, "item.techBleep", 1F, 1F);
                        link.setChanged();
                    }
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }
            case RADAR: {
                if (player.isShiftKeyDown()) return InteractionResult.SUCCESS;
                if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                        && level.getBlockEntity(core) instanceof TrackingRadarEntity radar) {
                    Legacy3Network.sendRadarSyncTo(serverPlayer, radar);
                    NetworkHooks.openScreen(serverPlayer, radar, buf -> buf.writeBlockPos(core));
                }
                return InteractionResult.SUCCESS;
            }
            default:
                return InteractionResult.PASS;
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && !BUILDING.get()) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes all shell cells and optionally destroys the core with drops, like the dummyable dismantle. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.getBlock() instanceof Legacy3MultiblockBlock block) {
                Direction facing = coreState.getValue(FACING);
                for (BlockPos pos : Legacy3Layout.positions(block.kind, core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    if (level.getBlockState(pos).is(Legacy3Registration.LEGACY3_PART.get())) level.removeBlock(pos, false);
                }
                if (destroyCore && level.getBlockState(core).is(block)) level.destroyBlock(core, true);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
