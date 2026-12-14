package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Port of {@code com.hbm.inventory.recipes.RadiolysisRecipes}: the radiolysis chamber consumes
 * 100 mB of the input fluid per operation and adds the two output amounts to its two output tanks.
 *
 * <p>The original built this map in {@code registerRadiolysis()} from the water entry plus every
 * {@code CrackingRecipes} entry, so the identical table is reproduced here with the original order
 * and amounts. All thirteen entries are resolvable because every fluid they name is ported; the
 * cracking recipes themselves stay data-driven in {@code hbm:cracking} and are not duplicated by
 * this class.</p>
 */
public final class RadiolysisRecipes {
    /** One output tank's fluid and the amount added per operation. */
    public record FluidOutput(HbmFluid fluid, int amount) { }

    /** The original {@code Pair<FluidStack, FluidStack>}. */
    public record Pair(FluidOutput left, FluidOutput right) { }

    private static final Map<HbmFluid, Pair> RADIOLYSIS = new LinkedHashMap<>();

    static {
        put(HbmFluids.WATER, HbmFluids.PEROXIDE, 80, HbmFluids.HYDROGEN, 20);
        put(HbmFluids.OIL, HbmFluids.CRACKOIL, 80, HbmFluids.PETROLEUM, 20);
        put(HbmFluids.BITUMEN, HbmFluids.OIL, 80, HbmFluids.AROMATICS, 20);
        put(HbmFluids.SMEAR, HbmFluids.NAPHTHA, 60, HbmFluids.PETROLEUM, 40);
        put(HbmFluids.GAS, HbmFluids.PETROLEUM, 30, HbmFluids.UNSATURATEDS, 20);
        put(HbmFluids.DIESEL, HbmFluids.KEROSENE, 40, HbmFluids.PETROLEUM, 30);
        put(HbmFluids.DIESEL_CRACK, HbmFluids.KEROSENE, 40, HbmFluids.PETROLEUM, 30);
        put(HbmFluids.KEROSENE, HbmFluids.PETROLEUM, 60, HbmFluids.NONE, 0);
        put(HbmFluids.WOODOIL, HbmFluids.HEATINGOIL, 40, HbmFluids.AROMATICS, 10);
        put(HbmFluids.XYLENE, HbmFluids.AROMATICS, 80, HbmFluids.PETROLEUM, 20);
        put(HbmFluids.HEATINGOIL_VACUUM, HbmFluids.HEATINGOIL, 80, HbmFluids.REFORMGAS, 20);
        put(HbmFluids.REFORMATE, HbmFluids.UNSATURATEDS, 40, HbmFluids.REFORMGAS, 60);
        put(HbmFluids.BIOGAS, HbmFluids.PETROLEUM, 20, HbmFluids.AROMATICS, 20);
    }

    /** Input consumed per operation; fixed in the original {@code crack()} method. */
    public static final int INPUT_AMOUNT = 100;

    private RadiolysisRecipes() { }

    private static void put(HbmFluid input, HbmFluid left, int leftAmount, HbmFluid right, int rightAmount) {
        RADIOLYSIS.put(input, new Pair(new FluidOutput(left, leftAmount), new FluidOutput(right, rightAmount)));
    }

    @Nullable public static Pair get(HbmFluid input) {
        if (input == null || input.isNone()) return null;
        return RADIOLYSIS.get(input);
    }

    /** Every entry, in the original registration order. */
    public static Map<HbmFluid, Pair> all() {
        return Collections.unmodifiableMap(RADIOLYSIS);
    }
}
