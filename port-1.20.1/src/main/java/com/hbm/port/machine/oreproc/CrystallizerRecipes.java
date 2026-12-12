package com.hbm.port.machine.oreproc;

import com.hbm.port.api.fluid.HbmFluid;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of the lookup half of {@code CrystallizerRecipes}. */
public final class CrystallizerRecipes {
    private CrystallizerRecipes() { }

    /**
     * {@code CrystallizerRecipes.getOutput(stack, tankType)}: the first recipe whose ingredient
     * matches the stack and whose acid equals the tank type. The original also fell back to the
     * ore dictionary; the port's ingredients carry the tag form directly.
     */
    @Nullable
    public static CrystallizerRecipe getOutput(Level level, ItemStack stack, HbmFluid type) {
        if (level == null || stack.isEmpty() || type == null || type.isNone()) return null;
        for (CrystallizerRecipe recipe : level.getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get())) {
            if (recipe.acid() != type) continue;
            if (recipe.input().test(stack)) return recipe;
        }
        return null;
    }
}
