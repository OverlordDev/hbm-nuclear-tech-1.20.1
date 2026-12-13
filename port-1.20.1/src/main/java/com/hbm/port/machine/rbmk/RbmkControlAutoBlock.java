package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code RBMKControlAuto}: the automatic control column. The same block class covers
 * {@code rbmk_control_auto} and {@code rbmk_control_reasim_auto}; the ReaSim variant is a
 * {@link RbmkPoweredBlock} and therefore needs the original 5,000 HE per movement tick.
 *
 * <p>Right-click opens the original four-number/function GUI, now a Forge menu; the values are
 * sent server-side through {@link RbmkControlAutoNetwork} after the original 20 block distance
 * check.</p>
 */
public class RbmkControlAutoBlock extends RbmkColumnBlock implements RbmkPoweredBlock {
    public final boolean powered;

    public RbmkControlAutoBlock(Properties properties, boolean powered) {
        super(properties, RbmkControlAutoEntity::new);
        this.powered = powered;
    }

    @Override
    public boolean isPoweredColumn() {
        return this.powered;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof RbmkControlAutoEntity auto)) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        NetworkHooks.openScreen(serverPlayer, auto, buffer -> buffer.writeBlockPos(pos));
        RbmkControlAutoNetwork.sendSync(serverPlayer, pos, auto.settingsTag());
        return InteractionResult.SUCCESS;
    }
}
