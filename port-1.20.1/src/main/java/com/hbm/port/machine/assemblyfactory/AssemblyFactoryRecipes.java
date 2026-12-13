package com.hbm.port.machine.assemblyfactory;

import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Deterministic lookup helpers for the {@code hbm:assembly_factory} recipes. The recipe manager does
 * not guarantee iteration order, so every list is sorted by recipe id before it is handed out, like
 * the assembly machine helpers.
 */
public final class AssemblyFactoryRecipes {
    /** Blueprint pool of the plate recipes, from {@code GenericRecipes.POOL_PREFIX_ALT + "plates"}. */
    public static final String POOL_PLATES = "alt.plates";
    /** Auto-switch group of the plate recipes, from the original {@code "autoswitch.plates"} group. */
    public static final String GROUP_PLATES = "autoswitch.plates";
    /** Auto-switch group of the four cyclotron powder recipes, from the original {@code "autoswitch.cyclotron"}. */
    public static final String GROUP_CYCLOTRON = "autoswitch.cyclotron";
    /** Pools with at least one ported recipe; the creative blueprint variants use this list. */
    public static final List<String> KNOWN_POOLS = List.of(POOL_PLATES);

    private AssemblyFactoryRecipes() { }

    public static List<AssemblyFactoryRecipe> all(Level level) {
        if (level == null) return List.of();
        return level.getRecipeManager().getAllRecipesFor(AssemblyFactoryRegistration.FACTORY_TYPE.get()).stream()
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString()))
                .toList();
    }

    /**
     * Recipes usable with the supplied blueprint pool. A null pool only exposes recipes that are
     * not pooled at all, which is exactly the original
     * {@code recipe.isPooled() && !recipe.isPartOfPool(ItemBlueprints.grabPool(blueprint))} rule.
     */
    public static List<AssemblyFactoryRecipe> available(Level level, @Nullable String pool) {
        String actualPool = pool == null ? "" : pool;
        return all(level).stream()
                .filter(recipe -> recipe.pool() == null || recipe.pool().equals(actualPool))
                .toList();
    }

    public static List<AssemblyFactoryRecipe> inGroup(Level level, @Nullable String group) {
        if (group == null) return List.of();
        return all(level).stream().filter(recipe -> group.equals(recipe.group())).toList();
    }

    @Nullable
    public static AssemblyFactoryRecipe byId(Level level, @Nullable String id) {
        if (level == null || id == null || id.isEmpty() || "null".equals(id)) return null;
        try {
            ResourceLocation key = new ResourceLocation(id);
            return level.getRecipeManager().byKey(key)
                    .filter(candidate -> candidate instanceof AssemblyFactoryRecipe)
                    .map(candidate -> (AssemblyFactoryRecipe) candidate)
                    .orElse(null);
        } catch (net.minecraft.ResourceLocationException exception) {
            return null;
        }
    }
}
