package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code PyroOvenRecipes.recipes}.
 *
 * <p>The original kept an ordered {@code ArrayList} and returned the first entry whose fluid and
 * item halves matched. The port reads the loaded {@code hbm:pyro_oven} recipes and applies the same
 * two tests in {@link #matches}. The id sort only makes the scan deterministic; the original set has
 * no pair of entries that can match the same machine state, because a recipe without an item input
 * refuses a filled input slot and a recipe without a fluid input still needs its item.</p>
 */
final class PyroOvenRecipes {
    private PyroOvenRecipes() { }

    @Nullable static PyroOvenRecipe find(Level level, HbmFluid tankType, ItemStack input) {
        if (level == null) return null;
        List<PyroOvenRecipe> candidates = new ArrayList<>();
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof PyroOvenRecipe pyro && pyro.getType() == PyroCokerRegistration.PYRO_OVEN_TYPE.get()) {
                candidates.add(pyro);
            }
        }
        candidates.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
        for (PyroOvenRecipe recipe : candidates) {
            if (matches(recipe, tankType, input)) return recipe;
        }
        return null;
    }

    /** {@code TileEntityMachinePyroOven.doesRecipeMatch}, both halves. */
    static boolean matches(PyroOvenRecipe recipe, HbmFluid tankType, ItemStack input) {
        if (recipe.hasInputFluid() && (tankType == null || tankType != recipe.inputFluid().fluid())) return false;
        return recipe.matchesItem(input);
    }
}
