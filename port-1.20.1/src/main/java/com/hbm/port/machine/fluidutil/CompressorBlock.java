package com.hbm.port.machine.fluidutil;

import java.util.List;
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
 * Port of {@code com.hbm.blocks.machine.MachineCompressor} and
 * {@code MachineCompressorCompact}: one block class with a {@code compact} flag, the original
 * dimensions/offsets from {@link CompressorLayout}, hardness 10, resistance 20 and the
 * {@code block_steel_machine} texture. The core renders the steel cube; every other cell is an
 * invisible shell part. Both machines open the original {@code GUICompressor} through the core or
 * any shell cell.
 */
public class CompressorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final boolean compact;

    public CompressorBlock(Properties properties, boolean compact) {
        super(properties);
        this.compact = compact;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public boolean isCompact() { return this.compact; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        BlockPos core = CompressorLayout.coreFromAnchor(anchor, facing, this.compact);
        if (!CompressorLayout.canPlace(context.getLevel(), core, anchor, facing, this.compact)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.compact ? new CompressorCompactEntity(pos, state) : new CompressorNormalEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (this.compact) {
            return createTickerHelper(type, FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT_ENTITY.get(), CompressorCompactEntity::tick);
        }
        return createTickerHelper(type, FluidUtilRegistration.MACHINE_COMPRESSOR_ENTITY.get(), CompressorNormalEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = CompressorLayout.coreFromAnchor(pos, facing, this.compact);
        level.setBlock(core, state, 3);
        List<BlockPos> occupied = this.compact
                ? CompressorLayout.compactOccupiedPositions(core, facing)
                : CompressorLayout.normalOccupiedPositions(core, facing);
        FluidUtilParts.create(level, core, occupied, p -> CompressorLayout.isPort(core, facing, p, this.compact));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the compressor GUI from the core. */
    public static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof CompressorEntity compressor && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, compressor, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof CompressorEntity compressor) {
                    Containers.dropContents(level, pos, compressor);
                }
                FluidUtilParts.dismantle(level, pos, false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
