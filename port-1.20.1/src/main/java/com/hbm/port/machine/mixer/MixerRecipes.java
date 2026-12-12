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
     * The FRACKSOL entry list is the only one with a ported entry (the WATER/PETROLEUM/sulfur
     * route); its SULFURIC_ACID route is skipped because that fluid is not in the port.
     */
    public static final List<String> SKIPPED_OUTPUTS = List.of(
            "COOLANT", "CRYOGEL", "NITAN", "ENDERJUICE", "SALIENT", "COLLOID", "PHOSGENE", "MUSTARDGAS",
            "IONGEL", "EGG", "FISHOIL", "SUNFLOWEROIL", "FULLERENE", "SOLVENT", "SULFURIC_ACID",
            "NITRIC_ACID", "RADIOSOLVENT", "SCHRABIDIC", "PETROIL", "LUBRICANT", "BIOFUEL",
            "NITROGLYCERIN", "THORIUM_SALT", "SYNGAS", "OXYHYDROGEN", "PETROIL_LEADED",
            "GASOLINE_LEADED", "COALGAS_LEADED", "DIESEL_REFORM", "DIESEL_CRACK_REFORM",
            "KEROSENE_REFORM", "CHLOROCALCITE_SOLUTION", "CHLOROCALCITE_MIX", "PHEROMONE_M",
            "BAUXITE_SOLUTION", "LYE", "ALUMINA", "PERFLUOROMETHYL", "BITUMEN");

    /**
     * The 49 original recipe entries that cannot be expressed with the ported items and fluids.
     * Labels repeat the output fluid and, for multi-entry outputs, the distinguishing input.
     */
    public static final List<String> SKIPPED_ENTRIES = List.of(
            "COOLANT", "CRYOGEL", "NITAN", "FRACKSOL (SULFURIC_ACID route)", "ENDERJUICE", "SALIENT",
            "COLLOID", "PHOSGENE", "MUSTARDGAS", "IONGEL", "EGG", "FISHOIL", "SUNFLOWEROIL", "FULLERENE",
            "SOLVENT (NAPHTHA)", "SOLVENT (NAPHTHA_CRACK)", "SOLVENT (NAPHTHA_DS)", "SOLVENT (NAPHTHA_COKER)",
            "SULFURIC_ACID", "NITRIC_ACID", "RADIOSOLVENT", "SCHRABIDIC", "PETROIL",
            "LUBRICANT (HEATINGOIL)", "LUBRICANT (FISHOIL)", "LUBRICANT (SUNFLOWEROIL)",
            "BIOFUEL (FISHOIL)", "BIOFUEL (SUNFLOWEROIL)", "NITROGLYCERIN (PETROLEUM)",
            "NITROGLYCERIN (FISHOIL)", "THORIUM_SALT", "SYNGAS", "OXYHYDROGEN (AIR)",
            "OXYHYDROGEN (OXYGEN)", "PETROIL_LEADED", "GASOLINE_LEADED", "COALGAS_LEADED", "DIESEL_REFORM",
            "DIESEL_CRACK_REFORM", "KEROSENE_REFORM", "CHLOROCALCITE_SOLUTION", "CHLOROCALCITE_MIX",
            "PHEROMONE_M", "BAUXITE_SOLUTION", "LYE", "ALUMINA (F.dust)", "ALUMINA (CRYOLITE chunk)",
            "PERFLUOROMETHYL", "BITUMEN");
}
