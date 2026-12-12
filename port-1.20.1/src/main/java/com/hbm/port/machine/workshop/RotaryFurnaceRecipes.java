package com.hbm.port.machine.workshop;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helpers for the ported {@code hbm:rotary_furnace} recipes, equivalent to the static list
 * of {@code RotaryFurnaceRecipes}.
 *
 * <p>The original iterated its registration list and skipped a recipe when it needed a fluid the
 * machine's tank did not hold. Data-pack recipes have no stable order, so the port sorts by id and
 * then applies the same pass. The two ported entries do not overlap, so the order never changes
 * the result.</p>
 */
public final class RotaryFurnaceRecipes {
    private static final Comparator<RotaryFurnaceRecipe> BY_ID =
            Comparator.comparing(recipe -> recipe.getId().toString());

    private RotaryFurnaceRecipes() { }

    /** Every loaded rotary furnace recipe in deterministic id order. */
    public static List<RotaryFurnaceRecipe> all(Level level) {
        if (level == null) return List.of();
        List<RotaryFurnaceRecipe> recipes = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(WorkshopRegistration.ROTARY_FURNACE_TYPE.get()));
        recipes.sort(BY_ID);
        return recipes;
    }

    /** {@code RotaryFurnaceRecipes.getRecipe(FluidType fluid, ItemStack... inputs)}. */
    @Nullable
    public static RotaryFurnaceRecipe find(Level level, HbmFluid fluid, ItemStack... inputs) {
        List<ItemStack> stacks = new ArrayList<>(inputs.length);
        for (ItemStack stack : inputs) if (stack != null && !stack.isEmpty()) stacks.add(stack);
        for (RotaryFurnaceRecipe recipe : all(level)) {
            if (recipe.fluid() != null && recipe.fluid() != fluid) continue;
            if (recipe.matches(stacks)) return recipe;
        }
        return null;
    }

    @Nullable
    public static RotaryFurnaceRecipe byId(Level level, ResourceLocation id) {
        if (level == null) return null;
        Recipe<?> recipe = level.getRecipeManager().byKey(id).orElse(null);
        return recipe instanceof RotaryFurnaceRecipe rotary ? rotary : null;
    }
}
