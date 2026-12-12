package com.hbm.port.material.tool.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Implemented by every ported item that carries the original HBM ability lists.
 *
 * <p>This replaces the abstract {@code ItemToolAbility}/{@code ItemSwordAbility} base classes: the
 * 1.20.1 items derive from the vanilla tool classes, so the ability data and the helper methods are
 * provided through this interface instead.</p>
 */
public interface IAbilityTool {
    /** The abilities this item instance supports, exactly as registered in {@code ModItems}. */
    AvailableAbilities abilities();

    default boolean canOperate(ItemStack stack) {
        return true;
    }

    default ToolAbilityConfiguration getConfiguration(ItemStack stack) {
        return ToolAbilityConfiguration.get(this, stack);
    }

    default void setConfiguration(ItemStack stack, ToolAbilityConfiguration configuration) {
        ToolAbilityConfiguration.set(stack, configuration);
    }

    /**
     * Breaks one extra block for an area ability. Mirrors {@code ItemToolAbility.breakExtraBlock}:
     * the block is checked against the tool, the reference block hardness and the break event before
     * its drops are spawned at the reference position.
     */
    default void breakExtraBlock(Level level, BlockPos pos, Player player, BlockPos refPos) {
        ToolAbilityBreaker.breakExtraBlock(level, pos, player, this, refPos);
    }

    /** Only the items of this slice have no special operation conditions. */
    default Item self() {
        return (Item) this;
    }
}
