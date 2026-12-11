package com.hbm.port.machine.centrifuge;

import javax.annotation.Nullable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of {@code CentrifugeRecipes.getOutput}: recipe lookup through the 1.20 recipe manager. */
public final class CentrifugeRecipes {
    private CentrifugeRecipes() { }

    @Nullable public static CentrifugeRecipe find(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return level.getRecipeManager()
                .getRecipeFor(CentrifugeRegistration.CENTRIFUGE_TYPE.get(), new SimpleContainer(stack), level)
                .orElse(null);
    }

    /** Returns up to four output stacks, or null when there is no recipe for the input. */
    @Nullable public static ItemStack[] getOutput(Level level, ItemStack stack) {
        CentrifugeRecipe recipe = find(level, stack);
        return recipe == null ? null : recipe.copyOutputs();
    }
}
