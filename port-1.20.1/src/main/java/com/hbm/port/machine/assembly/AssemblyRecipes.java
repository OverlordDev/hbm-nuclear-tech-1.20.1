package com.hbm.port.machine.assembly;

import com.hbm.port.block.pile.PileRegistration;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;

/**
 * Deterministic lookup helpers for the assembly recipes. The recipe manager itself does not
 * guarantee iteration order, so every list is sorted by recipe id before it is handed out.
 */
public final class AssemblyRecipes {
    /** Blueprint pool of the five plate recipes, from {@code GenericRecipes.POOL_PREFIX_ALT + "plates"}. */
    public static final String POOL_PLATES = "alt.plates";
    /** Auto-switch group of the five plate recipes, from the original "autoswitch.plates" group. */
    public static final String GROUP_PLATES = "autoswitch.plates";
    /** Pools with at least one ported recipe; the creative blueprint variants use this list. */
    public static final List<String> KNOWN_POOLS = List.of(POOL_PLATES);

    private AssemblyRecipes() { }

    public static List<AssemblyRecipe> all(Level level) {
        if (level == null) return List.of();
        return level.getRecipeManager().getAllRecipesFor(AssemblyRegistration.ASSEMBLY_TYPE.get()).stream()
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString()))
                .toList();
    }

    /**
     * Recipes usable with the supplied blueprint pool. A null pool only exposes recipes that are
     * not pooled at all, which is exactly the original
     * {@code recipe.isPooled() && !recipe.isPartOfPool(ItemBlueprints.grabPool(blueprint))} rule.
     */
    public static List<AssemblyRecipe> available(Level level, @Nullable String pool) {
        String actualPool = pool == null ? "" : pool;
        var available = all(level).stream()
                .filter(recipe -> recipe.pool() == null || recipe.pool().equals(actualPool))
                .toList();
        if (level == null || !actualPool.isEmpty()) return available;
        var recipes = new java.util.ArrayList<>(available);
        recipes.add(com.hbm.port.block.machines3.Machines3Registration.strandRecipe());
        recipes.addAll(pileRecipes(level));
        return List.copyOf(recipes);
    }

    private static List<AssemblyRecipe> pileRecipes(Level level) {
        if (level == null) return List.of();
        return level.getRecipeManager().getAllRecipesFor(PileRegistration.ASSEMBLY.get()).stream()
                .sorted(Comparator.comparing(AssemblyRecipe::getId)).toList();
    }

    public static List<AssemblyRecipe> inGroup(Level level, @Nullable String group) {
        if (group == null) return List.of();
        return java.util.stream.Stream.concat(all(level).stream(), pileRecipes(level).stream())
                .filter(recipe -> group.equals(recipe.group())).toList();
    }
}
