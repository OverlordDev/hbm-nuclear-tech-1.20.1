package com.hbm.port.machine.mixer;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;

/**
 * Deterministic lookup helpers for the industrial mixer recipes. The recipe manager does not
 * guarantee iteration order, so every list is sorted by recipe id before it is handed out; this
 * keeps the machine's {@code recipeIndex} stable between runs, like the original per-fluid array.
 */
public final class MixerRecipes {
    private MixerRecipes() { }

    public static List<MixerRecipe> all(Level level) {
        if (level == null) return List.of();
        return level.getRecipeManager().getAllRecipesFor(MixerRegistration.MIXER_TYPE.get()).stream()
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString()))
                .toList();
    }

    /** {@code MixerRecipes.getOutput(FluidType)}, sorted by id for a deterministic index. */
    public static List<MixerRecipe> forOutput(@Nullable Level level, @Nullable HbmFluid type) {
        if (level == null || type == null || type.isNone()) return List.of();
        return all(level).stream().filter(recipe -> recipe.outputFluid() == type).toList();
    }

    /**
     * Output fluids of the original {@code MixerRecipes.registerDefaults} table that are not ported.
     * Empty since the recipes2b slice: PHEROMONE_M joined once {@code pill_herbal} was registered
     * and BAUXITE_SOLUTION once the bauxite stone block was. (The three leaded fuels were ported
     * once the chemblk slice registered {@code fuel_additive_antiknock}.)
     */
    public static final List<String> SKIPPED_OUTPUTS = List.of();

    /**
     * The original recipe entries that cannot be expressed with the ported items and fluids.
     * Empty: the full 50-entry table is loaded.
     */
    public static final List<String> SKIPPED_ENTRIES = List.of();
}
