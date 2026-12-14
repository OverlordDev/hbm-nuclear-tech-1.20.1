package com.hbm.port.machine.anvil;

import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.recipes.anvil.AnvilSmithingRecipe}.
 * The 1.7.10 LBSM config override is intentionally absent because GeneralConfig is not ported.
 */
public class AnvilSmithingRecipe {
    public int tier;
    private final ItemStack output;
    private final AnvilIngredient left;
    private final AnvilIngredient right;
    private boolean shapeless = false;

    public AnvilSmithingRecipe(int tier, ItemStack out, AnvilIngredient left, AnvilIngredient right) {
        this.tier = tier;
        this.output = out;
        this.left = left;
        this.right = right;
    }

    public AnvilSmithingRecipe makeShapeless() {
        this.shapeless = true;
        return this;
    }

    public boolean matches(ItemStack left, ItemStack right) {
        return matchesInt(left, right) != -1;
    }

    public int matchesInt(ItemStack left, ItemStack right) {
        if (doesStackMatch(left, this.left) && doesStackMatch(right, this.right)) return 0;
        if (shapeless) return doesStackMatch(right, this.left) && doesStackMatch(left, this.right) ? 1 : -1;
        return -1;
    }

    public boolean doesStackMatch(ItemStack input, AnvilIngredient recipe) {
        return input.getCount() >= recipe.stacksize && recipe.matches(input);
    }

    public ItemStack getSimpleOutput() {
        return output.copy();
    }

    public ItemStack getOutput(ItemStack left, ItemStack right) {
        return getSimpleOutput();
    }

    public int amountConsumed(int index, boolean mirrored) {
        if (index == 0) return mirrored ? right.stacksize : left.stacksize;
        if (index == 1) return mirrored ? left.stacksize : right.stacksize;
        return 0;
    }

    public AnvilIngredient left() {
        return left;
    }

    public AnvilIngredient right() {
        return right;
    }
}
