package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluid;
import javax.annotation.Nullable;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code RefineryRecipes.getRefinery(FluidType)}. The original was a
 * direct hash map lookup keyed by the input fluid; the port scans the loaded recipes for the entry
 * whose input matches. There is exactly one ported entry per fluid, so the result is
 * deterministic.
 */
final class RefineryRecipes {
    private RefineryRecipes() { }

    @Nullable static RefineryRecipe find(Level level, HbmFluid type) {
        if (level == null || type == null || type.isNone()) return null;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof RefineryRecipe refinery && refinery.getType() == RefineryRegistration.REFINERY_TYPE.get()
                    && refinery.input() == type) {
                return refinery;
            }
        }
        return null;
    }
}
