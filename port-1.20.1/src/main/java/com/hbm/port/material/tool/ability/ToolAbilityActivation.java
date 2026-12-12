package com.hbm.port.material.tool.ability;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Activation port.
 *
 * <p>In the original the {@code ABILITY_CYCLE} keybind defaulted to {@code -99}, which is the right
 * mouse button ({@code mouse button - 100}); that is why the tooltip says "Right click to cycle
 * through presets!" and "Sneak-click to go to first preset!". The port wires the same default
 * directly to the right-click events instead of running a keybind + client packet, because the
 * right click already reaches the server authoritatively. No other activation semantics are
 * introduced.</p>
 */
public final class ToolAbilityActivation {
    private ToolAbilityActivation() { }

    /** Cycles the preset of the held stack; {@code toFirst} is the original sneak-click behaviour. */
    public static boolean cycle(Player player, ItemStack stack, boolean toFirst) {
        if (player.level().isClientSide) return false;
        if (!(stack.getItem() instanceof IAbilityTool tool)) return false;
        if (!tool.canOperate(stack)) return false;

        ToolAbilityConfiguration config = tool.getConfiguration(stack);
        if (config.presets.size() < 2) return false;

        if (toFirst) {
            config.currentPreset = 0;
        } else {
            config.currentPreset = (config.currentPreset + 1) % config.presets.size();
        }

        tool.setConfiguration(stack, config);
        ToolPreset preset = config.getActivePreset();
        player.displayClientMessage(preset.getMessage(), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.25F, preset.isNone() ? 0.75F : 1.25F);
        return true;
    }
}
