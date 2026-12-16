package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Port of {@code com.hbm.inventory.recipes.CompressorRecipes}.
 *
 * <p>The original key is {@code Pair<FluidType, Integer>} of input type and input pressure; the
 * value is the input amount, the output {@code FluidStack} (type, amount, pressure) and the
 * duration in ticks. All five original entries are ported with their exact values now that
 * {@code LPG}, {@code BLOOD}, {@code HEAVYOIL}, {@code PERFLUOROMETHYL} and
 * {@code PERFLUOROMETHYL_COLD} exist in {@code HbmFluids}. The map is not a datapack recipe type,
 * exactly like the original {@code SerializableRecipe} registry that also fed NEI.</p>
 */
public final class CompressorRecipes {
    /** {@code recipes}: keyed by input fluid and pressure bucket. */
    public static final Map<Key, CompressorRecipe> RECIPES = new LinkedHashMap<>();

    /** Empty: all five original compressor recipes are ported. */
    public static final String[] SKIPPED = {};

    static {
        // Original registration order in CompressorRecipes.registerDefaults.
        RECIPES.put(new Key(HbmFluids.PETROLEUM, 0), new CompressorRecipe(2_000, HbmFluids.PETROLEUM, 2_000, 1, 20));
        RECIPES.put(new Key(HbmFluids.PETROLEUM, 1), new CompressorRecipe(2_000, HbmFluids.LPG, 1_000, 0, 20));
        RECIPES.put(new Key(HbmFluids.BLOOD, 3), new CompressorRecipe(1_000, HbmFluids.HEAVYOIL, 250, 0, 200));
        RECIPES.put(new Key(HbmFluids.PERFLUOROMETHYL, 0), new CompressorRecipe(1_000, HbmFluids.PERFLUOROMETHYL, 1_000, 1, 50));
        RECIPES.put(new Key(HbmFluids.PERFLUOROMETHYL, 1), new CompressorRecipe(1_000, HbmFluids.PERFLUOROMETHYL_COLD, 1_000, 0, 50));
    }

    private CompressorRecipes() { }

    public static CompressorRecipe get(HbmFluid type, int pressure) {
        return RECIPES.get(new Key(type, pressure));
    }

    /** {@code CompressorRecipe}. */
    public record CompressorRecipe(int inputAmount, HbmFluid outputType, int outputAmount, int outputPressure, int duration) {
        /** {@code new CompressorRecipe(input, output)} defaults to 100 ticks. */
        public CompressorRecipe(int inputAmount, HbmFluid outputType, int outputAmount, int outputPressure) {
            this(inputAmount, outputType, outputAmount, outputPressure, 100);
        }
    }

    /** {@code Pair<FluidType, Integer>}. */
    public record Key(HbmFluid type, int pressure) { }
}
