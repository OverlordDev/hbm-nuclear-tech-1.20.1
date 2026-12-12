package com.hbm.port.material.tool.ability;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Server-side right-click activation for the ability tools. Mirrors
 * {@code ItemToolAbility#handleKeybind} for {@code ABILITY_CYCLE}, including the original guard
 * that skips cycling when the targeted block overrides {@code Block#use} (the old code compared the
 * declaring class of {@code onBlockActivated}).
 */
public final class ToolAbilityEvents {
    private ToolAbilityEvents() { }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide) return;
        Player player = event.getEntity();
        if (ToolAbilityActivation.cycle(player, player.getMainHandItem(), player.isShiftKeyDown())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide) return;
        if (overridesUse(event.getLevel(), event.getPos())) return;

        Player player = event.getEntity();
        if (ToolAbilityActivation.cycle(player, player.getMainHandItem(), player.isShiftKeyDown())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** True when the block has its own right-click behaviour, in which case the original did not cycle. */
    static boolean overridesUse(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        try {
            Method use = block.getClass().getMethod("use", BlockState.class, Level.class, BlockPos.class,
                    Player.class, InteractionHand.class, BlockHitResult.class);
            return use.getDeclaringClass() != BlockBehaviour.class;
        } catch (NoSuchMethodException | SecurityException exception) {
            return true;
        }
    }
}
