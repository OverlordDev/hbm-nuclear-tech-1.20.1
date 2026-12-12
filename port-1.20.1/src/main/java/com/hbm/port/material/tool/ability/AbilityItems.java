package com.hbm.port.material.tool.ability;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The behaviour that {@code ItemToolAbility}/{@code ItemSwordAbility} implemented directly in the
 * original, shared by the 1.20.1 tool classes.
 */
public final class AbilityItems {
    private AbilityItems() { }

    public static void addAbility(IAbilityTool tool, IBaseAbility ability, int level) {
        tool.abilities().addAbility(ability, level);
    }

    /**
     * Port of {@code ItemToolAbility#onBlockStartBreak}. Returning {@code true} suppresses the
     * vanilla break path, so the reference block is broken here as well, exactly like the original.
     */
    public static boolean onBlockStartBreak(IAbilityTool tool, ItemStack stack, BlockPos pos, Player player) {
        Level level = player.level();
        if (level.isClientSide) return false;
        if (!tool.canOperate(stack)) return false;

        BlockState state = level.getBlockState(pos);
        if (!stack.isCorrectToolForDrops(state)) return false;
        if (state.getDestroySpeed(level, pos) == -1.0F) return false;

        ToolAbilityConfiguration config = tool.getConfiguration(stack);
        ToolPreset preset = config.getActivePreset();
        ListTag enchantments = ToolAbilityBreaker.snapshotEnchantments(stack);

        try {
            preset.harvestAbility.preHarvestAll(preset.harvestAbilityLevel, level, player);
            boolean skipRef = preset.areaAbility.onDig(preset.areaAbilityLevel, level, pos, player, tool);
            if (!skipRef) {
                tool.breakExtraBlock(level, pos, player, pos);
            }
            preset.harvestAbility.postHarvestAll(preset.harvestAbilityLevel, level, player);
        } finally {
            ToolAbilityBreaker.restoreEnchantments(stack, enchantments);
        }
        return true;
    }

    /** The original {@code canHarvestBlock} returned true for any block while silk touch was active. */
    public static boolean isCorrectToolForDrops(IAbilityTool tool, ItemStack stack, BlockState state, boolean vanilla) {
        if (tool.getConfiguration(stack).getActivePreset().harvestAbility == IToolHarvestAbility.SILK) return true;
        return vanilla;
    }

    public static void applyWeaponAbilities(IAbilityTool tool, ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Level level = attacker.level();
        if (level.isClientSide || !(attacker instanceof Player player)) return;
        if (!tool.canOperate(stack)) return;

        tool.abilities().getWeaponAbilities().forEach((ability, abilityLevel) ->
                ability.onHit(abilityLevel, level, player, target, tool.self()));
    }

    /** The original {@code hasEffect} showed the enchantment glint while a preset was active. */
    public static boolean isFoil(IAbilityTool tool, ItemStack stack, boolean vanilla) {
        return vanilla || !tool.getConfiguration(stack).getActivePreset().isNone();
    }

    public static void appendHoverText(IAbilityTool tool, List<Component> tooltip) {
        tool.abilities().addInformation(tooltip);
    }
}
