package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluid;
import javax.annotation.Nullable;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code SolidificationRecipes.getOutput(FluidType)}. The original was a
 * direct hash map lookup; the port scans the loaded recipes for the entry whose input fluid matches.
 * There is exactly one ported entry per fluid, so the result is deterministic.
 */
final class SolidificationRecipes {
    private SolidificationRecipes() { }

    @Nullable static SolidificationRecipe find(Level level, HbmFluid type) {
        if (level == null || type == null || type.isNone()) return null;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof SolidificationRecipe solid && solid.getType() == LiquefactorRegistration.SOLIDIFIER_TYPE.get()
                    && solid.input() == type) {
                return solid;
            }
        }
        return null;
    }
}
