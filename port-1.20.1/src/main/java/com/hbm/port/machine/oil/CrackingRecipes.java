package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code CrackingRecipes.getCracking(FluidType)}. The original was a
 * direct hash-map lookup keyed by the input fluid; the port scans the loaded recipes for the entry
 * whose input matches. There is exactly one ported entry per fluid, so the result is
 * deterministic.
 */
final class CrackingRecipes {
    private CrackingRecipes() { }

    @Nullable static CrackingRecipe find(Level level, HbmFluid type) {
        if (level == null || type == null || type.isNone()) return null;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof CrackingRecipe cracking && cracking.getType() == CrackerRegistration.CRACKING_TYPE.get()
                    && cracking.input() == type) {
                return cracking;
            }
        }
        return null;
    }

    /** Every loaded {@code hbm:cracking} entry, in recipe-manager order. */
    static List<CrackingRecipe> all(Level level) {
        List<CrackingRecipe> result = new ArrayList<>();
        if (level == null) return result;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof CrackingRecipe cracking && cracking.getType() == CrackerRegistration.CRACKING_TYPE.get()) {
                result.add(cracking);
            }
        }
        return result;
    }
}
