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
 * duration in ticks. Only the petroleum entry can be ported because the other four target fluids
 * do not exist in this slice; they are listed in {@link #SKIPPED} so the merge can add them with
 * the fluid table. The map is not a datapack recipe type, exactly like the original
 * {@code SerializableRecipe} registry that also fed NEI.</p>
 */
public final class CompressorRecipes {
    /** {@code recipes}: keyed by input fluid and pressure bucket. */
    public static final Map<Key, CompressorRecipe> RECIPES = new LinkedHashMap<>();

    /**
     * The four original entries whose input or output fluid is not ported yet, in original order.
     * Adding {@code LPG}, {@code BLOOD}, {@code PERFLUOROMETHYL} and
     * {@code PERFLUOROMETHYL_COLD} to {@code HbmFluids} and moving these entries into
     * {@link #RECIPES} restores the full table.
     */
    public static final String[] SKIPPED = {
            "(PETROLEUM, 1) -> 1,000 mB LPG, pressure 0, input 2,000, 20 ticks (LPG missing)",
            "(BLOOD, 3) -> 250 mB HEAVYOIL, pressure 0, input 1,000, 200 ticks (BLOOD missing)",
            "(PERFLUOROMETHYL, 0) -> 1,000 mB PERFLUOROMETHYL, pressure 1, input 1,000, 50 ticks (fluid missing)",
            "(PERFLUOROMETHYL, 1) -> 1,000 mB PERFLUOROMETHYL_COLD, pressure 0, input 1,000, 50 ticks (fluid missing)"
    };

    static {
        // recipes.put(new Pair(Fluids.PETROLEUM, 0), new CompressorRecipe(2_000, new FluidStack(Fluids.PETROLEUM, 2_000, 1), 20));
        RECIPES.put(new Key(HbmFluids.PETROLEUM, 0), new CompressorRecipe(2_000, HbmFluids.PETROLEUM, 2_000, 1, 20));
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
