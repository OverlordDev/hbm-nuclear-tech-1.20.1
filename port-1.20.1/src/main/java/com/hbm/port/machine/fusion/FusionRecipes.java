package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.recipes.FusionRecipes}, the ten default fusion fuels.
 *
 * <p>Every value is the original {@code registerDefaults()} value: ignition and output energy in
 * KyU/t and TU/t, the neutron flux (the original divides the breeder capacity of 10,000 by a
 * constant), the RGB plasma colour, the 25,000 HE/t running cost, the 100 tick duration and the
 * fluid in/out amounts. The item outputs use the port's existing items: {@code powder_chlorophyte}
 * and {@code powder_balefire} from {@code MissingItemsRegistration}, {@code powder_gold} from
 * {@code ExtraMaterialsRegistration} and the {@code pellet_charged} ported by the materials slice.</p>
 *
 * <p>{@link #MAX_INPUT} is the original {@code registerPost()} value, the largest ignition energy
 * of the table, which the creative klystron feeds into the network every tick.</p>
 */
public final class FusionRecipes {
    /** {@code TileEntityFusionBreeder.capacity}, used by the original flux values. */
    public static final double BREEDER_CAPACITY = 10_000D;
    /** The original solenoid power cost shared by every default recipe. */
    public static final long SOLENOID = 25_000L;

    public static final List<FusionRecipe> ALL = new ArrayList<>();
    public static long MAX_INPUT;

    private FusionRecipes() { }

    static {
        // mostly for breeding helium and tritium, energy gains are enough to ignite TH4
        add(new FusionRecipe("fus.dd", 750_000L, 1_000_000L, BREEDER_CAPACITY / 200, 1F, 0.2F, 0.2F,
                new HbmFluid[]{HbmFluids.DEUTERIUM}, new int[]{20},
                null, HbmFluids.HELIUM4, 1_000));
        // early fuel
        add(new FusionRecipe("fus.do", 250_000L, 1_250_000L, BREEDER_CAPACITY / 200, 1F, 0.2F, 0.6F,
                new HbmFluid[]{HbmFluids.DEUTERIUM, HbmFluids.OXYGEN}, new int[]{10, 10},
                () -> item("pellet_charged"), null, 0));
        // medium fuel
        add(new FusionRecipe("fus.dt", 750_000L, 3_750_000L, BREEDER_CAPACITY / 100, 1F, 0.2F, 0.6F,
                new HbmFluid[]{HbmFluids.DEUTERIUM, HbmFluids.TRITIUM}, new int[]{10, 10},
                null, HbmFluids.HELIUM4, 1_000));
        // medium fuel, three klystrons or in tandem
        add(new FusionRecipe("fus.tcl", 2_500_000L, 6_250_000L, BREEDER_CAPACITY / 20, 0.8F, 0.6F, 0.4F,
                new HbmFluid[]{HbmFluids.TRITIUM, HbmFluids.CHLORINE}, new int[]{10, 10},
                () -> item("powder_chlorophyte"), null, 0));
        // medium fuel, aneutronic
        add(new FusionRecipe("fus.h3", 500_000L, 3_750_000L, 0D, 0.2F, 0.2F, 1F,
                new HbmFluid[]{HbmFluids.HELIUM3}, new int[]{20},
                null, HbmFluids.HELIUM4, 1_000));
        // medium fuel, in tandem with DD
        add(new FusionRecipe("fus.th4", 875_000L, 4_000_000L, BREEDER_CAPACITY / 20, 0.2F, 0.2F, 1F,
                new HbmFluid[]{HbmFluids.TRITIUM, HbmFluids.HELIUM4}, new int[]{10, 10},
                () -> item("pellet_charged"), null, 0));
        // high fuel, ignition exceeds klystron power, requires TH4 or H3
        add(new FusionRecipe("fus.cl", 3_750_000L, 10_000_000L, BREEDER_CAPACITY / 10, 1F, 0.6F, 0.2F,
                new HbmFluid[]{HbmFluids.CHLORINE}, new int[]{20},
                () -> item("powder_chlorophyte"), null, 0));
        // high fuel, requires chlorine phase to ignite
        add(new FusionRecipe("fus.dhc", 10_000_000L, 25_000_000L, BREEDER_CAPACITY / 5, 0.2F, 0.8F, 0.8F,
                new HbmFluid[]{HbmFluids.DHC}, new int[]{20},
                () -> item("powder_chlorophyte"), null, 0));
        // high fuel, low ignition point
        add(new FusionRecipe("fus.bf", 1_000_000L, 12_500_000L, BREEDER_CAPACITY / 5, 0.2F, 1F, 0.2F,
                new HbmFluid[]{HbmFluids.BALEFIRE, HbmFluids.AMAT}, new int[]{15, 5},
                () -> item("powder_balefire"), null, 0));
        // high fuel, high ignition point
        add(new FusionRecipe("fus.stellar", 10_000_000L, 50_000_000L, BREEDER_CAPACITY / 1, 1F, 0.4F, 0.1F,
                new HbmFluid[]{HbmFluids.STELLAR_FLUX}, new int[]{5},
                () -> item("powder_gold"), null, 0));

        MAX_INPUT = 0L;
        for (FusionRecipe recipe : ALL) MAX_INPUT = Math.max(MAX_INPUT, recipe.ignitionTemp);
    }

    private static void add(FusionRecipe recipe) {
        ALL.add(recipe);
    }

    private static ItemStack item(String name) {
        ItemStack stack = null;
        if ("pellet_charged".equals(name)) {
            stack = new ItemStack(MissingItems2Registration.item("pellet_charged"));
        } else if ("powder_gold".equals(name)) {
            stack = new ItemStack(ExtraMaterialsRegistration.item("powder_gold"));
        } else {
            stack = new ItemStack(MissingItemsRegistration.item(name));
        }
        return stack;
    }

    public static List<FusionRecipe> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** The original {@code recipeNameMap.get(name)}; {@code "null"} and unknown names are null. */
    public static FusionRecipe byName(String name) {
        if (name == null || name.isEmpty() || "null".equals(name)) return null;
        for (FusionRecipe recipe : ALL) if (recipe.name.equals(name)) return recipe;
        return null;
    }

    /** GUI/selector order, the original {@code recipeOrderedList} order. */
    public static int indexOf(String name) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).name.equals(name)) return i;
        return -1;
    }

    public static String nameAt(int index) {
        if (index < 0 || index >= ALL.size()) return "null";
        return ALL.get(index).name;
    }

    /**
     * One fusion fuel, the subset of {@code FusionRecipe} the torus uses. {@code outputItem} is
     * evaluated lazily because the item registry is not frozen when this table is built.
     */
    public static final class FusionRecipe {
        public final String name;
        public final long ignitionTemp;
        public final long outputTemp;
        public final double neutronFlux;
        public final float r;
        public final float g;
        public final float b;
        public final long power;
        public final int duration = 100;
        public final HbmFluid[] inputFluids;
        public final int[] inputAmounts;
        public final HbmFluid outputFluid;
        public final int outputAmount;
        private final java.util.function.Supplier<ItemStack> itemOutput;

        FusionRecipe(String name, long ignitionTemp, long outputTemp, double neutronFlux,
                float r, float g, float b, HbmFluid[] inputFluids, int[] inputAmounts,
                java.util.function.Supplier<ItemStack> itemOutput, HbmFluid outputFluid, int outputAmount) {
            this.name = name;
            this.ignitionTemp = ignitionTemp;
            this.outputTemp = outputTemp;
            this.neutronFlux = neutronFlux;
            this.r = r;
            this.g = g;
            this.b = b;
            this.power = SOLENOID;
            this.inputFluids = inputFluids;
            this.inputAmounts = inputAmounts;
            this.itemOutput = itemOutput;
            this.outputFluid = outputFluid;
            this.outputAmount = outputAmount;
        }

        /** The original {@code ChanceOutput} single item, or an empty stack. */
        public ItemStack outputItem() {
            return this.itemOutput == null ? ItemStack.EMPTY : this.itemOutput.get();
        }

        public boolean hasItemOutput() {
            return this.itemOutput != null;
        }
    }
}
