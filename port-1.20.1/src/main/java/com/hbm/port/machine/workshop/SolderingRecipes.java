package com.hbm.port.machine.workshop;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Lookup helpers for the ported {@code hbm:soldering} recipes and the original ingredient pools of
 * {@code SolderingRecipes.toppings}, {@code .pcb} and {@code .solder}, which the slot validation
 * and the container shift-click used.
 *
 * <p>The original iterated its registration list; data-pack recipes have no stable order, so the
 * port sorts by id and then applies the same matching pass.</p>
 */
public final class SolderingRecipes {
    public static final int GROUP_TOPPINGS = 0;
    public static final int GROUP_PCB = 1;
    public static final int GROUP_SOLDER = 2;

    private static final Comparator<SolderingRecipe> BY_ID =
            Comparator.comparing(recipe -> recipe.getId().toString());

    private SolderingRecipes() { }

    /** Every loaded soldering recipe in deterministic id order. */
    public static List<SolderingRecipe> all(Level level) {
        if (level == null) return List.of();
        List<SolderingRecipe> recipes = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(WorkshopRegistration.SOLDERING_TYPE.get()));
        recipes.sort(BY_ID);
        return recipes;
    }

    /** {@code SolderingRecipes.getRecipe(ItemStack[] inputs)} with the six machine input slots. */
    @Nullable
    public static SolderingRecipe find(Level level, ItemStack... inputs) {
        if (inputs.length < 6) return null;
        ItemStack[] toppings = {inputs[0], inputs[1], inputs[2]};
        ItemStack[] pcb = {inputs[3], inputs[4]};
        ItemStack[] solder = {inputs[5]};
        for (SolderingRecipe recipe : all(level)) {
            if (recipe.matches(toppings, pcb, solder)) return recipe;
        }
        return null;
    }

    @Nullable
    public static SolderingRecipe byId(Level level, ResourceLocation id) {
        if (level == null) return null;
        Recipe<?> recipe = level.getRecipeManager().byKey(id).orElse(null);
        return recipe instanceof SolderingRecipe soldering ? soldering : null;
    }

    /** The original static ingredient pool of one group, built from the loaded recipes. */
    public static List<WorkshopIngredient> pool(Level level, int group) {
        List<WorkshopIngredient> pool = new ArrayList<>();
        for (SolderingRecipe recipe : all(level)) {
            for (WorkshopIngredient ingredient : group(recipe, group)) {
                boolean duplicate = false;
                for (WorkshopIngredient existing : pool) {
                    if (existing.ingredient().equals(ingredient.ingredient())) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) pool.add(ingredient);
            }
        }
        return List.copyOf(pool);
    }

    /** {@code isItemValidForSlot}: the stack is part of the group's original ingredient pool. */
    public static boolean matchesGroup(Level level, int group, ItemStack stack) {
        for (WorkshopIngredient ingredient : pool(level, group)) if (ingredient.ingredient().test(stack)) return true;
        return false;
    }

    /** The ingredients of one group of a recipe, in original order. */
    public static List<WorkshopIngredient> group(SolderingRecipe recipe, int group) {
        return switch (group) {
            case GROUP_TOPPINGS -> recipe.toppings();
            case GROUP_PCB -> recipe.pcb();
            case GROUP_SOLDER -> recipe.solder();
            default -> List.of();
        };
    }
}
