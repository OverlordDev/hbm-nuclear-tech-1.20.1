package com.hbm.port.machine.cyclotron;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Deterministic lookup helpers for the PUREX recipes. The recipe manager does not guarantee
 * iteration order, so every list is sorted by recipe id before it is handed out. The original
 * {@code PUREXRecipes.recipeNameMap} and {@code autoSwitchGroups} lookups are reproduced from that
 * sorted list.
 */
public final class PurexRecipes {
    /** {@code PUREXRecipes} registers 52 recipes by default (two of them only with naquadria). */
    public static final int ORIGINAL_RECIPES = 52;

    private PurexRecipes() { }

    public static List<PurexRecipe> all(Level level) {
        if (level == null) return List.of();
        return level.getRecipeManager().getAllRecipesFor(CyclotronRegistration.PUREX_TYPE.get()).stream()
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString()))
                .toList();
    }

    /** Looks a recipe up by its original internal name ({@code purex.uzh}). */
    @Nullable
    public static PurexRecipe byName(Level level, String name) {
        for (PurexRecipe recipe : all(level)) if (recipe.name().equals(name)) return recipe;
        return null;
    }

    /** Looks a recipe up by its registered id, without the recipe manager's type cast. */
    @Nullable
    public static PurexRecipe byId(Level level, @Nullable String id) {
        if (level == null || id == null || id.isEmpty() || "null".equals(id)) return null;
        try {
            ResourceLocation key = new ResourceLocation(id);
            return level.getRecipeManager().byKey(key)
                    .filter(candidate -> candidate instanceof PurexRecipe)
                    .map(candidate -> (PurexRecipe) candidate)
                    .orElse(null);
        } catch (ResourceLocationException exception) {
            return null;
        }
    }

    /** {@code GenericRecipes.autoSwitchGroups}: the recipes of one group, in deterministic order. */
    public static List<PurexRecipe> group(Level level, @Nullable String autoSwitch) {
        if (autoSwitch == null) return List.of();
        List<PurexRecipe> result = new ArrayList<>();
        for (PurexRecipe recipe : all(level)) if (autoSwitch.equals(recipe.autoSwitch())) result.add(recipe);
        return List.copyOf(result);
    }

    /** Group name to recipe names, for documentation and tests. */
    public static Map<String, List<String>> groups(Level level) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (PurexRecipe recipe : all(level)) {
            if (recipe.autoSwitch() == null) continue;
            result.computeIfAbsent(recipe.autoSwitch(), key -> new ArrayList<>()).add(recipe.name());
        }
        return Map.copyOf(result);
    }

    /**
     * Ids that the original machine had but that cannot be expressed with the ported content.
     * The pile and depleted-Watz rows were ported by the recipes2b slice once their rod and
     * pellet items were registered; the HES326/327 and schrab/hes Watz rows stay out because
     * their {@code nugget_euphemium} output is not registered, the naquadria rows because the
     * port has no naquadria nugget (the original registers them only when that ore exists),
     * the vitrification rows need the unported {@code nuclear_waste_vitrified} item and
     * {@code purex.schraranium} needs the unported {@code ingot_schraranium}.
     */
    public static final List<String> SKIPPED_NAMES = List.of(
            "purex.pwrhes326", "purex.pwrhes327",
            "purex.watzschrab", "purex.watzhes",
            "purex.watznaqadah", "purex.watznaqadria",
            "purex.vitliquid", "purex.vitgaseous", "purex.vitsolid",
            "purex.schraranium");
}
