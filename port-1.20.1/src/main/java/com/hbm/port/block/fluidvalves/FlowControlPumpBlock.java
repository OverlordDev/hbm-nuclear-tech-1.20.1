package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
 * Port of {@code com.hbm.blocks.network.FlowControlPump}: a {@code BlockDummyable} with
 * dimensions {@code {0, 0, 0, 0, 1, 1}} and offset 0, i.e. a 3 x 1 x 1 line along the facing
 * axis with the core in the middle and the two end cells as fluid ports. The core renders the
 * pump model (the original {@code flow_control_pump.obj} replaced by a static model using the
 * original {@code flow_control_pump.png}); the two end cells are invisible full-cube parts.
 *
 * <p>Right click with the fluid identifier sets the tank type and prints the original chat
 * message; any other non-sneaking right click on the core or either part opens the GUI.</p>
 */
public class FlowControlPumpBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public FlowControlPumpBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos pos = context.getClickedPos();
        if (!context.getLevel().getBlockState(pos.relative(facing)).canBeReplaced()) return null;
        if (!context.getLevel().getBlockState(pos.relative(facing.getOpposite())).canBeReplaced()) return null;
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) FlowControlPumpParts.placeParts(level, pos, state);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlowControlPumpEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, FluidValvesRegistration.FLOW_CONTROL_PUMP_ENTITY.get(), FlowControlPumpEntity::tick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return useAtCore(level, player, hand, pos);
    }

    /** Shared core/part interaction: identifier first, then GUI unless sneaking. */
    static InteractionResult useAtCore(Level level, Player player, InteractionHand hand, BlockPos corePos) {
        if (!(level.getBlockEntity(corePos) instanceof FlowControlPumpEntity pump)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ItemFluidIdentifier) {
            HbmFluid type = ItemFluidIdentifier.getPrimary(held);
            if (!level.isClientSide) {
                pump.tank.setTankType(type);
                pump.setChanged();
                level.sendBlockUpdated(corePos, pump.getBlockState(), pump.getBlockState(), Block.UPDATE_CLIENTS);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!")
                        .withStyle(ChatFormatting.YELLOW), false);
            }
            return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (!player.isShiftKeyDown()) {
            // Original FMLNetworkHandler.openGui on the client; the server side only returns true.
            if (level.isClientSide) FlowControlPumpScreen.open(corePos, pump);
            return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) FlowControlPumpParts.removeParts(level, pos, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
