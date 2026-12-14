package com.hbm.port.energy.wiring;

import com.hbm.port.block.door.DoorRegistration;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.UniNodespace;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

final class ControlBlock extends BaseEntityBlock {
    static final BooleanProperty ON = BlockStateProperties.POWERED;
    static final DirectionProperty FACING = BlockStateProperties.FACING;

    ControlBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ON, false).setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ON, FACING); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ControlEntity(pos, state); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (this == WiringRegistration.DIODE.get()) return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().getOpposite());
        return defaultBlockState();
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> list, TooltipFlag flag) {
        if (this == WiringRegistration.DIODE.get()) list.add(Component.literal("Limits throughput and restricts flow direction").withStyle(ChatFormatting.GOLD));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (this != WiringRegistration.SWITCH.get() || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) toggle(server, pos, state);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (this == WiringRegistration.DETECTOR.get() && level instanceof ServerLevel server
                && state.getValue(ON) != level.hasNeighborSignal(pos)) toggle(server, pos, state);
    }

    private void toggle(ServerLevel level, BlockPos pos, BlockState state) {
        boolean on = !state.getValue(ON);
        level.setBlock(pos, state.setValue(ON, on), UPDATE_CLIENTS);
        level.playSound(null, pos, DoorRegistration.REACTOR_START, SoundSource.BLOCKS, 1, on ? 1 : 0.85F);
        if (!on) UniNodespace.destroyNode(level, pos);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WiringRegistration.CONTROL.get(), CableEntity::serverTick);
    }

    static final class ControlEntity extends CableEntity {
        ControlEntity(BlockPos pos, BlockState state) { super(WiringRegistration.CONTROL.get(), pos, state); }

        @Override public void tick(ServerLevel level) {
            // The deprecated TileEntityDiode inherits the ordinary six-sided cable unchanged.
            if (getBlockState().is(WiringRegistration.DIODE.get()) || getBlockState().getValue(ON)) super.tick(level);
        }
    }
}
