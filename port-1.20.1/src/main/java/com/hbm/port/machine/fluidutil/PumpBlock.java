package com.hbm.port.machine.fluidutil;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Port of {@code com.hbm.blocks.machine.MachinePump}: one block class for both pumps, dimensions
 * {@code {3, 0, 1, 1, 1, 1}}, offset 1, hardness 5, resistance 10. The core renders the original
 * {@code block_copper} / {@code block_steel} cube and every other cell of the 3 x 4 x 3 body is an
 * invisible shell part. The original has no GUI, so right-clicking does nothing.
 */
public class PumpBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final boolean steam;

    public PumpBlock(Properties properties, boolean steam) {
        super(properties.noOcclusion());
        this.steam = steam;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public boolean isSteam() { return this.steam; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        BlockPos core = PumpLayout.coreFromAnchor(anchor, facing);
        if (!PumpLayout.canPlace(context.getLevel(), core, anchor, facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.steam ? new SteamPumpEntity(pos, state) : new ElectricPumpEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (this.steam) return createTickerHelper(type, FluidUtilRegistration.PUMP_STEAM_ENTITY.get(), PumpEntity::tick);
        return createTickerHelper(type, FluidUtilRegistration.PUMP_ELECTRIC_ENTITY.get(), PumpEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = PumpLayout.coreFromAnchor(pos, facing);
        level.setBlock(core, state, 3);
        FluidUtilParts.create(level, core, PumpLayout.occupiedPositions(core, facing), p -> PumpLayout.isPort(core, facing, p));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) FluidUtilParts.dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
