package com.hbm.port.material.tool.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.handler.ability.IToolHarvestAbility}.
 *
 * <p>SILK and LUCK are the two harvest abilities the steel/titanium/cobalt tools use, so they are
 * the two ported here. Both work exactly like the original: the enchantment is put on the held
 * stack for the duration of one harvest and removed afterwards. The original's SMELTER, SHREDDER,
 * CENTRIFUGE, CRYSTALLIZER and MERCURY abilities need recipe backends (and items) outside this
 * slice and no ported tool lists them; they are not ported.</p>
 */
public interface IToolHarvestAbility extends IBaseAbility {
    default void preHarvestAll(int level, Level world, Player player) { }

    default void postHarvestAll(int level, Level world, Player player) { }

    /**
     * You must call {@code harvestBlock} to actually break the block. The reference drop position
     * replaces the original static {@code dropX/dropY/dropZ} fields.
     */
    default void onHarvestBlock(int level, Level world, BlockPos pos, Player player, BlockState state,
            BlockPos dropPos) {
        ToolAbilityBreaker.harvestBlock(false, world, pos, player, player.getMainHandItem(), dropPos);
    }

    int SORT_ORDER_BASE = 100;

    // region handlers
    IToolHarvestAbility NONE = new IToolHarvestAbility() {
        @Override public String getName() { return ""; }
        @Override public int sortOrder() { return SORT_ORDER_BASE; }
    };

    IToolHarvestAbility SILK = new IToolHarvestAbility() {
        @Override public String getName() { return "tool.ability.silktouch"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilitySilk; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 1; }

        @Override
        public void preHarvestAll(int level, Level world, Player player) {
            ToolAbilityBreaker.applyHarvestEnchantment(player, ToolAbilityBreaker.SILK, 1);
        }

        @Override
        public void postHarvestAll(int level, Level world, Player player) {
            ToolAbilityBreaker.clearHarvestEnchantment(player, ToolAbilityBreaker.SILK);
        }
    };

    IToolHarvestAbility LUCK = new IToolHarvestAbility() {
        /** Original {@code powerAtLevel}. */
        int[] powerAtLevel = { 1, 2, 3, 4, 5, 9 };

        @Override public String getName() { return "tool.ability.luck"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityLuck; }
        @Override public int levels() { return powerAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + powerAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 2; }

        @Override
        public void preHarvestAll(int level, Level world, Player player) {
            ToolAbilityBreaker.applyHarvestEnchantment(player, ToolAbilityBreaker.FORTUNE, powerAtLevel[level]);
        }

        @Override
        public void postHarvestAll(int level, Level world, Player player) {
            ToolAbilityBreaker.clearHarvestEnchantment(player, ToolAbilityBreaker.FORTUNE);
        }
    };
    // endregion handlers

    IToolHarvestAbility[] ABILITIES = { NONE, SILK, LUCK };

    static IToolHarvestAbility getByName(String name) {
        for (IToolHarvestAbility ability : ABILITIES) {
            if (ability.getName().equals(name)) return ability;
        }
        return NONE;
    }
}
