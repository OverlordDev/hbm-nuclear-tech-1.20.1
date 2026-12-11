package com.hbm.port.machine.shredder;

import javax.annotation.Nullable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ShredderRecipes.getShredderResult}, backed by the 1.20 recipe manager. The
 * original fell back to a scrap item for every unmatched input; scrap does not exist in the port,
 * so an unmatched input has no result and is rejected by the input slots.
 */
public final class ShredderRecipes {
    private ShredderRecipes() { }

    @Nullable public static ShredderRecipe find(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return level.getRecipeManager()
                .getRecipeFor(ShredderRegistration.SHREDDER_TYPE.get(), new SimpleContainer(stack), level)
                .orElse(null);
    }

    /** Returns every declared output, or null when the input has no recipe. */
    @Nullable public static ItemStack[] getOutputs(Level level, ItemStack stack) {
        ShredderRecipe recipe = find(level, stack);
        return recipe == null ? null : recipe.copyOutputs();
    }

    /** Convenience equivalent of the original single-result lookup. */
    @Nullable public static ItemStack getShredderResult(Level level, ItemStack stack) {
        ShredderRecipe recipe = find(level, stack);
        return recipe == null ? null : recipe.getResultItem(level.registryAccess());
    }
}
