package com.hbm.port.machine.diesel;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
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
 * Port of {@code com.hbm.blocks.machine.MachineDiesel}: a single block container of
 * {@code Material.iron}, hardness 5, resistance 10 and the {@code block_steel} texture. The
 * original model is a TESR ({@code RenderDieselGen}) that rotates with the metadata; this slice
 * renders the standard steel cube on every face, which matches the block's texture contract and
 * keeps the machine single-block like the original.
 *
 * <p>Right-clicking opens the diesel GUI from the server side. The original random smoke
 * particles and the look-overlay tooltip are not ported; the fuel-efficiency values are
 * documented on {@link DieselEntity} and in {@code merge/diesel/NOTES.md}.</p>
 */
public class DieselBlock extends BaseEntityBlock {
    public DieselBlock(Properties properties) {
        super(properties.noOcclusion());
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DieselEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, DieselRegistration.MACHINE_DIESEL_ENTITY.get(), DieselEntity::serverTick);
    }

    /** {@code IGUIProvider}: the original opens its container on right click. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof DieselEntity diesel && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, diesel, pos);
        }
        return InteractionResult.CONSUME;
    }
}
