package com.hbm.port.machine.turbinereformer;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helper mirroring {@code ReformingRecipes.getOutput(FluidType)}. The original was a direct
 * hash-map lookup keyed by the input fluid; the port scans the loaded recipes for the entry whose
 * input matches. There is exactly one ported entry per fluid, so the result is deterministic.
 */
public final class ReformingRecipes {
    private ReformingRecipes() { }

    @Nullable public static ReformingRecipe find(Level level, HbmFluid type) {
        if (level == null || type == null || type.isNone()) return null;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof ReformingRecipe reforming && reforming.getType() == TurbineReformerRegistration.REFORMING_TYPE.get()
                    && reforming.input() == type) {
                return reforming;
            }
        }
        return null;
    }

    /** Every loaded {@code hbm:reforming} entry, in recipe-manager order. */
    public static List<ReformingRecipe> all(Level level) {
        List<ReformingRecipe> result = new ArrayList<>();
        if (level == null) return result;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof ReformingRecipe reforming && reforming.getType() == TurbineReformerRegistration.REFORMING_TYPE.get()) {
                result.add(reforming);
            }
        }
        return result;
    }
}
