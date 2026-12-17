package com.hbm.port.material.tool.ability;

import com.hbm.port.machine.shredder.ShredderRecipes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.handler.ability.IToolHarvestAbility}.
 *
 * <p>SILK, LUCK and SMELTER are the harvest abilities the ported tools use and all three work like
 * the original. SILK and LUCK put the enchantment on the held stack for the duration of one harvest
 * and remove it afterwards. SMELTER replaces each block drop with its furnace result and then breaks
 * the block without the default drops. The original's SHREDDER, CENTRIFUGE, CRYSTALLIZER and MERCURY
 * abilities need recipe backends (and items) outside this slice and no ported tool lists them; they
 * are not ported.</p>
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

    /** Original {@code IToolHarvestAbility.SMELTER}: breaks the block and drops its furnace result. */
    IToolHarvestAbility SMELTER = new IToolHarvestAbility() {
        @Override public String getName() { return "tool.ability.smelter"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityFurnace; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 3; }

        @Override
        public void onHarvestBlock(int level, Level world, BlockPos pos, Player player, BlockState state,
                BlockPos dropPos) {
            if (!(world instanceof ServerLevel serverLevel)) return;

            List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, serverLevel, pos,
                    serverLevel.getBlockEntity(pos)));
            boolean doesSmelt = false;

            for (int i = 0; i < drops.size(); i++) {
                ItemStack input = drops.get(i).copy();
                if (input.isEmpty()) continue;
                SmeltingRecipe recipe = serverLevel.getRecipeManager()
                        .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(input), serverLevel)
                        .orElse(null);
                if (recipe == null) continue;
                ItemStack result = recipe.getResultItem(serverLevel.registryAccess()).copy();
                result.setCount(result.getCount() * input.getCount());
                drops.set(i, result);
                doesSmelt = true;
            }

            ToolAbilityBreaker.harvestBlock(doesSmelt, world, pos, player, player.getMainHandItem(), dropPos);

            if (doesSmelt) {
                for (ItemStack drop : drops) {
                    if (!drop.isEmpty()) Block.popResource(world, dropPos, drop.copy());
                }
            }
        }
    };
    /** Original {@code IToolHarvestAbility.SHREDDER}: the block drops its shredder result instead, scrap excluded. */
    IToolHarvestAbility SHREDDER = new IToolHarvestAbility() {
        @Override public String getName() { return "tool.ability.shredder"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityShredder; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 4; }

        @Override
        public void onHarvestBlock(int level, Level world, BlockPos pos, Player player, BlockState state,
                BlockPos dropPos) {
            ItemStack result = ShredderRecipes.getShredderResult(world, new ItemStack(state.getBlock()));
            boolean doesShred = result != null && !result.isEmpty()
                    && !"scrap".equals(ForgeRegistries.ITEMS.getKey(result.getItem()).getPath());

            ToolAbilityBreaker.harvestBlock(doesShred, world, pos, player, player.getMainHandItem(), dropPos);

            if (doesShred) Block.popResource(world, dropPos, result.copy());
        }
    };
    // endregion handlers

    IToolHarvestAbility[] ABILITIES = { NONE, SILK, LUCK, SMELTER, SHREDDER };

    static IToolHarvestAbility getByName(String name) {
        for (IToolHarvestAbility ability : ABILITIES) {
            if (ability.getName().equals(name)) return ability;
        }
        return NONE;
    }
}
