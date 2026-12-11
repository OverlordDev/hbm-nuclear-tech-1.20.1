package com.hbm.port.machine.oil;

import javax.annotation.Nullable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code LiquefactionRecipes.getOutput}: the original consulted a
 * {@code HashMap} with exact stack, wildcard-metadata and ore-dictionary keys; the 1.20 recipe
 * manager performs the same matching through the recipe's {@code Ingredient}. An input without a
 * ported recipe has no result and is rejected by the input slot, like the original.
 */
final class LiquefactionRecipes {
    private LiquefactionRecipes() { }

    @Nullable static LiquefactionRecipe find(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return level.getRecipeManager()
                .getRecipeFor(LiquefactorRegistration.LIQUEFACTOR_TYPE.get(), new SimpleContainer(stack), level)
                .orElse(null);
    }
}
