package com.hbm.port.machine.welder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helpers for the ported {@code hbm:arc_welder} recipes, equivalent to the static list of
 * {@code ArcWelderRecipes}. The original iterated its registration list; data-pack recipes have no
 * stable order, so the port sorts by id and then applies the same matching pass. No two ported
 * entries overlap, so the choice of order never changes the result.
 */
public final class ArcWelderRecipes {
    private static final Comparator<ArcWelderRecipe> BY_ID =
            Comparator.comparing(recipe -> recipe.getId().toString());

    private ArcWelderRecipes() { }

    /** Every loaded arc welder recipe in deterministic id order. */
    public static List<ArcWelderRecipe> all(Level level) {
        if (level == null) return List.of();
        List<ArcWelderRecipe> recipes = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(WelderRegistration.ARC_WELDER_TYPE.get()));
        recipes.sort(BY_ID);
        return recipes;
    }

    /** {@code ArcWelderRecipes.getRecipe(ItemStack...)}. */
    @Nullable
    public static ArcWelderRecipe find(Level level, ItemStack... inputs) {
        List<ItemStack> stacks = new ArrayList<>(inputs.length);
        for (ItemStack stack : inputs) if (stack != null && !stack.isEmpty()) stacks.add(stack);
        for (ArcWelderRecipe recipe : all(level)) {
            if (recipe.matches(stacks)) return recipe;
        }
        return null;
    }

    @Nullable
    public static ArcWelderRecipe byId(Level level, ResourceLocation id) {
        if (level == null) return null;
        Recipe<?> recipe = level.getRecipeManager().byKey(id).orElse(null);
        return recipe instanceof ArcWelderRecipe welder ? welder : null;
    }
}
