package com.hbm.port.machine.anvil;

import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side construction crafting, ported from {@code AnvilCraftPacket.Handler} and
 * {@code com.hbm.util.InventoryUtil.doesPlayerHaveAStacks / giveChanceStacksToPlayer}.
 * All checks and removals happen against copies first, so a failed recipe consumes nothing.
 */
public final class AnvilCrafting {
    private AnvilCrafting() { }

    /** Same count formula as AnvilCraftPacket. */
    public static int countFor(AnvilConstructionRecipe recipe, int mode) {
        if (mode == 1) {
            return recipe.output.size() > 1 ? 64 : (recipe.output.get(0).stack.getMaxStackSize() / recipe.output.get(0).stack.getCount());
        }
        return 1;
    }

    /**
     * The common server path used by the packet handler and by the game tests.
     * @return true if at least one craft was performed
     */
    public static boolean craft(Player player, int tier, int recipeIndex, int mode) {
        List<AnvilConstructionRecipe> recipes = AnvilRecipes.selectableRecipes();
        if (recipeIndex < 0 || recipeIndex >= recipes.size()) return false;
        AnvilConstructionRecipe recipe = recipes.get(recipeIndex);
        if (!recipe.isTierValid(tier)) return false;

        int count = countFor(recipe, mode);
        boolean crafted = false;
        for (int i = 0; i < count; i++) {
            if (doesPlayerHaveAStacks(player, recipe.input, true)) {
                giveChanceStacksToPlayer(player, recipe.output);
                crafted = true;
            } else {
                break;
            }
        }
        return crafted;
    }

    /**
     * Port of InventoryUtil.doesPlayerHaveAStacks. The inventory is copied and only
     * written back when every ingredient was found.
     */
    public static boolean doesPlayerHaveAStacks(Player player, List<AnvilIngredient> stacks, boolean shouldRemove) {
        List<ItemStack> original = player.getInventory().items;
        ItemStack[] inventory = new ItemStack[original.size()];
        boolean[] modified = new boolean[original.size()];
        AnvilIngredient[] input = new AnvilIngredient[stacks.size()];

        for (int i = 0; i < input.length; i++) {
            input[i] = stacks.get(i).copy();
        }

        for (int i = 0; i < original.size(); i++) {
            ItemStack stack = original.get(i);
            inventory[i] = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        }

        for (int i = 0; i < input.length; i++) {
            AnvilIngredient stack = input[i];

            for (int j = 0; j < inventory.length; j++) {
                ItemStack inv = inventory[j];
                if (inv.isEmpty() || !stack.matches(inv)) continue;

                int size = Math.min(stack.stacksize, inv.getCount());
                stack.stacksize -= size;
                inv.shrink(size);
                modified[j] = true;

                if (stack.stacksize <= 0) {
                    input[i] = null;
                    break;
                }

                if (inv.isEmpty()) {
                    inventory[j] = ItemStack.EMPTY;
                }
            }
        }

        for (AnvilIngredient stack : input) {
            if (stack != null) return false;
        }

        if (shouldRemove) {
            for (int i = 0; i < original.size(); i++) {
                if (!inventory[i].isEmpty() && inventory[i].getCount() <= 0) {
                    original.set(i, ItemStack.EMPTY);
                } else if (modified[i]) {
                    original.set(i, inventory[i]);
                }
            }
        }

        return true;
    }

    /** Port of InventoryUtil.giveChanceStacksToPlayer. */
    public static void giveChanceStacksToPlayer(Player player, List<AnvilOutput> stacks) {
        for (AnvilOutput out : stacks) {
            if (out.chance == 1.0F || player.getRandom().nextFloat() < out.chance) {
                ItemStack copy = out.stack.copy();
                if (!player.getInventory().add(copy)) {
                    player.drop(copy, false);
                }
            }
        }
    }
}
