package com.hbm.port.machine.rbmk;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Single-block replacement for the auxiliary RBMK columns that open a GUI (boiler, heater,
 * outgasser, storage). In the original these are four-block dummyable columns and a right click
 * resolves the core through {@code findCore}; stage 2b has no dummy shell, so the clicked block is
 * the column itself.
 */
public class RbmkAuxColumnBlock extends RbmkColumnBlock {
    public RbmkAuxColumnBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory) {
        super(properties, factory);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player.getItemInHand(hand).getItem() instanceof RbmkLidItem && level.getBlockEntity(pos) instanceof RbmkColumnEntity column
                && !column.hasLid()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if ("rbmk_storage".equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .getKey(state.getBlock()).getPath())) {
                com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
            }
            if (level.getBlockEntity(pos) instanceof MenuProvider provider) player.openMenu(provider);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof Container container) {
            Containers.dropContents(level, pos, container);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
