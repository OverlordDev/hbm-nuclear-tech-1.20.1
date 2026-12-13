package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code CokerRecipes.getOutput(FluidType)}. The original was a direct hash
 * map lookup keyed by the input fluid; the port scans the loaded {@code hbm:coker} recipes for the
 * entry whose input matches. There is exactly one ported entry per fluid, so the result is unique.
 */
final class CokerRecipes {
    private CokerRecipes() { }

    @Nullable static CokerRecipe find(Level level, HbmFluid type) {
        if (level == null || type == null || type.isNone()) return null;
        Optional<CokerRecipe> match = all(level).stream().filter(recipe -> recipe.input() == type).findFirst();
        return match.orElse(null);
    }

    /** Every loaded coker entry, sorted by id, for the data audit in {@code PyroCokerGameTests}. */
    static List<CokerRecipe> all(Level level) {
        return level.getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe instanceof CokerRecipe)
                .map(recipe -> (CokerRecipe) recipe)
                .filter(recipe -> recipe.getType() == PyroCokerRegistration.COKER_TYPE.get())
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString()))
                .toList();
    }
}
