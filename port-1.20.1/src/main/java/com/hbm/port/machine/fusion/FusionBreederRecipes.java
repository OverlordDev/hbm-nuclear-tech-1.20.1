package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/**
 * Port of {@code com.hbm.inventory.recipes.FluidBreederRecipes}, the fluid half of the fusion
 * breeder.
 *
 * <p>The three original defaults are kept verbatim as declared entries: 1,000 mB of GAS into 1,000
 * mB of SYNGAS, 1,000 mB of LIGHTOIL into 1,000 mB of REFORMGAS and 1,000 mB of LIGHTOIL_CRACK into
 * 1,000 mB of REFORMGAS. The original stores the input fill as the key of a
 * {@code Pair<Integer, FluidStack>} and converts without losses, so one operation uses
 * {@code inputAmount} and produces {@code outputAmount} of the output type.</p>
 *
 * <p>Only entries whose two fluids exist in {@link HbmFluids} are resolved into {@link #all()}.
 * Neither SYNGAS nor REFORMGAS is ported yet, so the resolved table is empty and the breeder's
 * liquid mode stays inert: it needs the production chain that creates those gases, and adding the
 * two types without consumers would be an invented recipe. The declared table is exposed for the
 * game tests and for the day the fluids are ported.</p>
 */
public final class FusionBreederRecipes {
    /** One original {@code register(input, output)} call. */
    public record Entry(String inputName, int inputAmount, String outputName, int outputAmount) { }

    /** A resolved entry, both fluids present. */
    public record Recipe(HbmFluid input, int inputAmount, HbmFluid output, int outputAmount) { }

    /** {@code FluidBreederRecipes.registerDefaults()}, in declaration order. */
    public static final List<Entry> DECLARED = List.of(
            new Entry("GAS", 1_000, "SYNGAS", 1_000),
            new Entry("LIGHTOIL", 1_000, "REFORMGAS", 1_000),
            new Entry("LIGHTOIL_CRACK", 1_000, "REFORMGAS", 1_000));

    private static List<Recipe> recipes;

    private FusionBreederRecipes() { }

    public static List<Recipe> all() {
        if (recipes != null) return recipes;
        List<Recipe> list = new ArrayList<>();
        for (Entry entry : DECLARED) {
            HbmFluid input = HbmFluids.fromName(entry.inputName());
            HbmFluid output = HbmFluids.fromName(entry.outputName());
            if (input.isNone() || output.isNone()) continue;
            list.add(new Recipe(input, entry.inputAmount(), output, entry.outputAmount()));
        }
        recipes = List.copyOf(list);
        return recipes;
    }

    /** {@code FluidBreederRecipes.getOutput(type)}. */
    @Nullable
    public static Recipe getOutput(HbmFluid type) {
        if (type == null) return null;
        for (Recipe recipe : all()) if (recipe.input() == type) return recipe;
        return null;
    }
}
