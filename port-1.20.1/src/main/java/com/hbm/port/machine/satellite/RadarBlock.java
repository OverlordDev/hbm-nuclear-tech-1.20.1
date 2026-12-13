package com.hbm.port.machine.satellite;

import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineRadar}: material iron, hardness 5, resistance 10,
 * {@code machine_radar} texture, a single-cell block (the original was a plain {@code
 * BlockContainer}, not a dummyable one), weak power from {@link RadarEntity#getRedPower()} and the
 * original altitude refusal below y 55.
 *
 * <p>The original rendered the dish with a TESR (render type -1); the port ships a static cube and
 * keeps the client-side rotation fields of the block entity.</p>
 */
public class RadarBlock extends BaseEntityBlock {
    public RadarBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadarEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, SatelliteRegistration.RADAR_ENTITY.get(), RadarEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (pos.getY() < RadarEntity.RADAR_ALTITUDE) {
            if (level.isClientSide) player.displayClientMessage(
                    Component.literal("[Radar] Error: Radar altitude not sufficient.").withStyle(ChatFormatting.RED), false);
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide && !player.isShiftKeyDown()
                && level.getBlockEntity(pos) instanceof RadarEntity radar && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, radar, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public boolean isSignalSource(BlockState state) { return true; }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RadarEntity radar ? radar.getRedPower() : 0;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return this.defaultBlockState(); }
}
