package com.hbm.port.machine.industrial;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Port of {@code com.hbm.inventory.recipes.HydrotreatingRecipes}.
 *
 * <p>The original is a static map keyed by the input fluid; every entry is a triplet of a
 * hydrogen {@code FluidStack} (amount and pressure) and two output {@code FluidStack}s. All eight
 * original entries are resolvable in the port, so the table is complete. The JSON reload layer
 * ({@code hbmHydrotreating.json}) is not ported; the defaults are the only content. Each entry is
 * the recipe for a 100 mB operation, exactly as {@code TileEntityMachineHydrotreater.reform}
 * consumes it.</p>
 */
public final class HydrotreatingRecipes {
    /** One recipe: hydrogen in, two fluid outputs; amounts are per 100 mB of input. */
    public record Recipe(HbmFluid hydrogen, int hydrogenAmount, int hydrogenPressure,
                  HbmFluid output1, int output1Amount, HbmFluid output2, int output2Amount) { }

    private static final Map<HbmFluid, Recipe> RECIPES = new HashMap<>();

    static {
        put(HbmFluids.OIL, 5, HbmFluids.OIL_DS, 90, HbmFluids.SOURGAS, 15);
        put(HbmFluids.CRACKOIL, 5, HbmFluids.CRACKOIL_DS, 90, HbmFluids.SOURGAS, 15);
        put(HbmFluids.GAS, 5, HbmFluids.PETROLEUM, 80, HbmFluids.SOURGAS, 15);
        put(HbmFluids.DIESEL_CRACK, 10, HbmFluids.DIESEL, 80, HbmFluids.SOURGAS, 30);
        put(HbmFluids.DIESEL_CRACK_REFORM, 10, HbmFluids.DIESEL_REFORM, 80, HbmFluids.SOURGAS, 30);
        put(HbmFluids.COALOIL, 10, HbmFluids.COALGAS, 80, HbmFluids.SOURGAS, 15);
        put(HbmFluids.FLUE, 10, HbmFluids.CARBONDIOXIDE, 50, HbmFluids.SOURGAS, 30);
        put(HbmFluids.CARBONDIOXIDE, 10, HbmFluids.SPENTSTEAM, 50, HbmFluids.PETROLEUM, 25);
    }

    private HydrotreatingRecipes() { }

    private static void put(HbmFluid input, int hydrogen, HbmFluid output1, int amount1, HbmFluid output2, int amount2) {
        if (input == null || input.isNone() || output1 == null || output1.isNone() || output2 == null || output2.isNone()) {
            throw new IllegalStateException("Hydrotreating recipe fluid is not ported");
        }
        RECIPES.put(input, new Recipe(HbmFluids.HYDROGEN, hydrogen, 1, output1, amount1, output2, amount2));
    }

    /** {@code getOutput(FluidType)}; the hydrogen pressure is the original {@code 1}. */
    @Nullable public static Recipe getOutput(HbmFluid type) {
        return type == null ? null : RECIPES.get(type);
    }

    static int size() { return RECIPES.size(); }

    /** Guard used by the recipe table test; keeps an accidental duplicate from passing silently. */
    static boolean has(HbmFluid type) { return RECIPES.containsKey(type); }

    /** All eight original input fluids, in declaration order. */
    public static HbmFluid[] inputs() {
        return new HbmFluid[]{HbmFluids.OIL, HbmFluids.CRACKOIL, HbmFluids.GAS, HbmFluids.DIESEL_CRACK,
                HbmFluids.DIESEL_CRACK_REFORM, HbmFluids.COALOIL, HbmFluids.FLUE, HbmFluids.CARBONDIOXIDE};
    }
}
