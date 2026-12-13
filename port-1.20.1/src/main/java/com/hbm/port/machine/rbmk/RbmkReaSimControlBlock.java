package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code RBMKControlReaSim} ({@code RBMKControl(false)}): the manual control rod that
 * needs 5,000 HE per movement tick from a cable below it. The original GUI edits the extraction
 * target; the port opens the shared control screen, which writes the original {@code level} key
 * through {@link RbmkControlAutoNetwork}.
 */
public class RbmkReaSimControlBlock extends RbmkColumnBlock implements RbmkPoweredBlock {

    public RbmkReaSimControlBlock(Properties properties) {
        super(properties, (pos, state) -> new RbmkControlManualEntity(
                RbmkStage3Registration.RBMK_CONTROL_REASIM_ENTITY.get(), pos, state));
    }

    @Override
    public boolean isPoweredColumn() {
        return true;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof RbmkControlEntity control)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                (id, inventory, p) -> new RbmkControlMenu(id, inventory, pos),
                Component.translatable("container.rbmkControl")), buffer -> buffer.writeBlockPos(pos));
        RbmkControlAutoNetwork.sendSync(serverPlayer, pos, control.settingsTag());
        return InteractionResult.SUCCESS;
    }
}
