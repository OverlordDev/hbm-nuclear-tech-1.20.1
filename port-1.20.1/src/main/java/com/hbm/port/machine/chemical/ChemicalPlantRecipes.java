package com.hbm.port.machine.chemical;

import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Deterministic lookup helpers for the chemical plant recipes. The recipe manager does not
 * guarantee iteration order, so every list is sorted by recipe id before it is handed out.
 */
public final class ChemicalPlantRecipes {
    private ChemicalPlantRecipes() { }

    public static List<ChemicalPlantRecipe> all(Level level) {
        if (level == null) return List.of();
        return level.getRecipeManager().getAllRecipesFor(ChemicalPlantRegistration.CHEMICAL_PLANT_TYPE.get()).stream()
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString()))
                .toList();
    }

    /**
     * Recipes usable with the supplied blueprint pool. A null pool only exposes recipes that are
     * not pooled at all, which is the original
     * {@code recipe.isPooled() && !recipe.isPartOfPool(ItemBlueprints.grabPool(blueprint))} rule.
     */
    public static List<ChemicalPlantRecipe> available(Level level, @Nullable String pool) {
        String actualPool = pool == null ? "" : pool;
        return all(level).stream()
                .filter(recipe -> recipe.pool() == null || recipe.pool().equals(actualPool))
                .toList();
    }

    /** Looks a recipe up by its original internal name ({@code chem.hydrogen}). */
    @Nullable
    public static ChemicalPlantRecipe byName(Level level, String name) {
        for (ChemicalPlantRecipe recipe : all(level)) if (recipe.name().equals(name)) return recipe;
        return null;
    }

    /** Looks a recipe up by its registered id, without the recipe manager's type cast. */
    @Nullable
    public static ChemicalPlantRecipe byId(Level level, @Nullable String id) {
        if (level == null || id == null || id.isEmpty() || "null".equals(id)) return null;
        try {
            ResourceLocation key = new ResourceLocation(id);
            return level.getRecipeManager().byKey(key)
                    .filter(candidate -> candidate instanceof ChemicalPlantRecipe)
                    .map(candidate -> (ChemicalPlantRecipe) candidate)
                    .orElse(null);
        } catch (ResourceLocationException exception) {
            return null;
        }
    }

    /**
     * Ids that the original machine had but that cannot be expressed with the ported content.
     * Empty since the exp1 slice: {@code chem.mutateanthrax} is ported with the serializer's
     * weighted {@code weighted_item_output} group (1 mutated / 79 dead / 20 inert anthrax,
     * exactly one pick per operation) plus its tiny nuclear-waste output.
     */
    public static final List<String> SKIPPED_NAMES = List.of();
}
