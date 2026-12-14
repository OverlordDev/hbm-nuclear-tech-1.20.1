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
     * The three leaded fuels need the unported {@code fuel_additive}, PHEROMONE_M needs the
     * unported {@code pill_herbal} and BAUXITE_SOLUTION needs the unported bauxite stone block.
     */
    public static final List<String> SKIPPED_OUTPUTS = List.of(
            "PETROIL_LEADED", "GASOLINE_LEADED", "COALGAS_LEADED", "PHEROMONE_M", "BAUXITE_SOLUTION");

    /**
     * The 5 original recipe entries that cannot be expressed with the ported items and fluids.
     * Labels repeat the output fluid and, for multi-entry outputs, the distinguishing input.
     */
    public static final List<String> SKIPPED_ENTRIES = List.of(
            "PETROIL_LEADED", "GASOLINE_LEADED", "COALGAS_LEADED", "PHEROMONE_M", "BAUXITE_SOLUTION");
}
