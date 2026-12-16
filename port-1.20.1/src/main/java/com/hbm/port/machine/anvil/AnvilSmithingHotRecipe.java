package com.hbm.port.machine.anvil;

import com.hbm.port.item.loot2.HotItem;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code AnvilSmithingHotRecipe}: inputs which are hot items must be at least half hot
 * ({@code ItemHot.getHeat(input) >= 0.5}), and two hot inputs with a hot output produce an output
 * carrying the average heat fraction of both inputs.
 */
public class AnvilSmithingHotRecipe extends AnvilSmithingRecipe {
    public AnvilSmithingHotRecipe(int tier, ItemStack out, AnvilIngredient left, AnvilIngredient right) {
        super(tier, out, left, right);
    }

    @Override
    public boolean doesStackMatch(ItemStack input, AnvilIngredient recipe) {
        if (input == null || input.isEmpty()) return false;
        if (input.getItem() instanceof HotItem && HotItem.getHeat(input) < 0.5D) return false;
        if (recipe.isItem()) {
            // ComparableStack ignores NBT; heated stacks carry the transient heat tag.
            ItemStack display = recipe.displayStack();
            return input.getCount() >= recipe.stacksize && input.is(display.getItem());
        }
        return super.doesStackMatch(input, recipe);
    }

    @Override
    public ItemStack getOutput(ItemStack left, ItemStack right) {
        ItemStack base = getSimpleOutput();
        if (left.getItem() instanceof HotItem && right.getItem() instanceof HotItem
                && base.getItem() instanceof HotItem) {
            double h1 = HotItem.getHeat(left);
            double h2 = HotItem.getHeat(right);
            return HotItem.heatUp(base, (h1 + h2) / 2D);
        }
        return base;
    }
}
