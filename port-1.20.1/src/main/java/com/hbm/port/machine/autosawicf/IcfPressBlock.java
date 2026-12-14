package com.hbm.port.machine.autosawicf;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * Port of {@code com.hbm.blocks.machine.MachineICFPress}: a single-block container that opens its
 * menu on right click and drops its eight slots on break ({@code MachineICFPress.breakBlock} spawned
 * every stack with the original 0.05 motion; 1.20.1 {@link Containers#dropContents} is the same
 * operation). The {@code iconTop}/{@code blockIcon} split is the {@code cube_bottom_top} model with
 * the original {@code machine_icf_press_top} and {@code machine_icf_press_side} textures.
 */
public class IcfPressBlock extends BaseEntityBlock {
    public IcfPressBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IcfPressEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AutosawIcfRegistration.MACHINE_ICF_PRESS_ENTITY.get(), IcfPressEntity::serverTick);
    }

    /** {@code MachineICFPress.onBlockActivated}: sneaking keeps the block's own behaviour. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.getBlockEntity(pos) instanceof IcfPressEntity press && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, press, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof IcfPressEntity press) {
                Containers.dropContents(level, pos, press);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
