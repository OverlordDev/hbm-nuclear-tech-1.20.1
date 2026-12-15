package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.exotic.ExoticRegistration;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.parts2.Parts2Registration;
import com.hbm.port.material.welded.WeldedPlateRegistration;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.inventory.recipes.PlasmaForgeRecipes} and the booster table of
 * {@code TileEntityFusionPlasmaForge}, restricted to the entries whose items and fluids exist in the
 * port.
 *
 * <p>Every ported recipe keeps the original {@code setInputEnergy}, {@code setup(duration, power)},
 * input counts and output. Eleven of them are the original welded-plate group
 * ({@code autoswitch.weldPlates}) - iron, steel, copper, titanium, zirconium, aluminium, TC alloy,
 * CD alloy, tungsten, CMB and osmiridium - because both the cast plate and the welded plate of
 * those materials are ported (the exotic five since the exotic1 slice). The twelfth is
 * {@code plsm.fusionvessel}, the 11 x 64 {@code fusion_component} + 4 quantum circuits recipe of the
 * vessel itself, whose items all exist. Four Dark Fusion Core recipes ({@code plsm.dfcemitter},
 * {@code plsm.dfcreceiver}, {@code plsm.dfcinjector}, {@code plsm.dfcstabilizer}) follow: every
 * original input is ported. The exp1 slice adds {@code plsm.dfccore} and the four AMS-core
 * recipes (their singularity inputs now exist), the two singularity conversions
 * ({@code plsm.bhole}, {@code plsm.sparksing}) and six expensive-mode recipes
 * ({@code plsm.exsteelplating}, {@code plsm.excircuit}, {@code plsm.exleadplating},
 * {@code plsm.excomputer}, {@code plsm.exgold}, {@code plsm.cmbtubes}). Still omitted:
 * {@code plsm.exheavyframe}/{@code exferroplating}/{@code explastic} (ANY-group ingot inputs the
 * single-item {@link Input} cannot express), {@code plsm.bronzetubes} (ANY-group input plus a
 * fluid output, which the port recipe has no field for) and the rest of the original table,
 * which needs materials or machines that are not ported (euphemium/chlorophyte plates as
 * outputs, ICF parts, {@code part_generic}); the ICF entries additionally need ANY-group inputs
 * and variant outputs the port's single-item {@link Input} cannot express.</p>
 *
 * <p>The original recipe manager keys recipes by name and drives the autoswitch groups; the port
 * keeps both, with the original declaration order as the group order. Recipes are not pooled: the
 * original only pools them in 528 mode, which the port does not have.</p>
 */
public final class FusionForgeRecipes {
    /** {@code GenericRecipes.POOL_PREFIX_528} is irrelevant outside 528 mode; only the group remains. */
    public static final String GROUP_PLATES = "autoswitch.weldPlates";

    /** One input slot of a recipe: at least {@code count} of {@code stack}, optionally tagged. */
    public record Input(ItemStack stack, int count, int variant) {
        public static Input of(ItemStack stack, int count) { return new Input(stack, count, -1); }

        public static Input variant(int variant, int count) {
            return new Input(FusionComponentItem.createStack(variant, 1), count, variant);
        }

        /** {@code AStack.matchesRecipe(stack, false)}: type, optional variant and stack size. */
        public boolean matches(ItemStack other) {
            if (other.isEmpty() || !other.is(this.stack.getItem()) || other.getCount() < this.count) return false;
            return this.variant < 0 || FusionComponentItem.variantOf(other) == this.variant;
        }

        /** {@code AStack.matchesRecipe(stack, true)}: the size is ignored by the autoswitch check. */
        public boolean matchesIngredient(ItemStack other) {
            if (other.isEmpty() || !other.is(this.stack.getItem())) return false;
            return this.variant < 0 || FusionComponentItem.variantOf(other) == this.variant;
        }
    }

    /** One {@code PlasmaForgeRecipe}. {@code inputFluid} is the single original fluid input. */
    public record Recipe(String name, long ignitionTemp, int duration, long power, List<Input> inputs,
                         @Nullable HbmFluid inputFluid, int inputFluidAmount, ItemStack output,
                         @Nullable String group) {

        public boolean hasFluidInput() { return this.inputFluid != null && this.inputFluidAmount > 0; }
    }

    /** One entry of {@code TileEntityFusionPlasmaForge.boosters}: item and the ticks it lasts. */
    public record Booster(ItemStack stack, int ticks) { }

    private static List<Recipe> recipes;
    private static List<Booster> boosters;

    private FusionForgeRecipes() { }

    /// RECIPES ///

    public static List<Recipe> all() {
        if (recipes != null) return recipes;
        List<Recipe> list = new ArrayList<>();

        // Welded plates, original declaration order.
        weld(list, "plsm.weldiron", "iron", 50, 100, null, 0);
        weld(list, "plsm.weldsteel", "steel", 50, 500, null, 0);
        weld(list, "plsm.weldcopper", "copper", 50, 1_000, null, 0);
        weld(list, "plsm.weldtitanium", "titanium", 300, 50_000, null, 0);
        weld(list, "plsm.weldzirconium", "zirconium", 300, 10_000, null, 0);
        weld(list, "plsm.weldaluminium", "aluminium", 150, 10_000, null, 0);
        weld(list, "plsm.weldtcalloy", "tcalloy", 600, 1_000_000, HbmFluids.OXYGEN, 1_000);
        weld(list, "plsm.weldcdalloy", "cdalloy", 600, 1_000_000, HbmFluids.OXYGEN, 1_000);
        weld(list, "plsm.weldtungsten", "tungsten", 600, 250_000, HbmFluids.OXYGEN, 1_000);
        weld(list, "plsm.weldcmb", "combine_steel", 600, 10_000_000, HbmFluids.REFORMGAS, 1_000);
        weld(list, "plsm.weldosmiridium", "osmiridium", 3_000, 50_000_000, HbmFluids.REFORMGAS, 16_000);

        addFusionVessel(list);
        addDfcRecipes(list);
        addExp1Recipes(list);

        recipes = List.copyOf(list);
        return recipes;
    }

    /** {@code plsm.weld<material>}: two cast plates into one welded plate, ignition 500,000. */
    private static void weld(List<Recipe> list, String name, String material, int duration, long power,
                             @Nullable HbmFluid fluid, int fluidAmount) {
        Item cast = Parts2Registration.item("plate_cast_" + material);
        if (cast == null) cast = ExoticRegistration.item("plate_cast_" + material);
        Item welded = WeldedPlateRegistration.item("plate_welded_" + material);
        if (welded == null) welded = ExoticRegistration.item("plate_welded_" + material);
        if (cast == null || welded == null) return;
        list.add(new Recipe(name, 500_000L, duration, power,
                List.of(Input.of(new ItemStack(cast), 2)), fluid, fluidAmount,
                new ItemStack(welded), GROUP_PLATES));
    }

    /**
     * The four {@code plsm.dfc<part>} recipes whose inputs all exist (original lines 290-297):
     * ignition 50,000,000, setup (1,200 ticks, 10,000,000 HE), 4,000 mB stellar flux each.
     * {@code plsm.dfccore} and the AMS cores follow in {@link #addExp1Recipes}.
     */
    private static void addDfcRecipes(List<Recipe> list) {
        Item weldedOsmiridium = ExoticRegistration.item("plate_welded_osmiridium");
        Item controllerQuantum = CircuitRegistration.item(CircuitType.CONTROLLER_QUANTUM);
        dfc(list, "plsm.dfcemitter", "dfc_emitter", HbmFluids.STELLAR_FLUX, 4_000, List.of(
                input(weldedOsmiridium, 16), input(ExoticRegistration.item("wire_dense_starmetal"), 16),
                input(controllerQuantum, 8), input(CircuitRegistration.item(CircuitType.CRYSTAL), 4)));
        dfc(list, "plsm.dfcreceiver", "dfc_receiver", HbmFluids.STELLAR_FLUX, 4_000, List.of(
                input(weldedOsmiridium, 16), input(ExoticRegistration.item("plate_cast_starmetal"), 16),
                input(controllerQuantum, 8)));
        dfc(list, "plsm.dfcinjector", "dfc_injector", HbmFluids.STELLAR_FLUX, 4_000, List.of(
                input(weldedOsmiridium, 16), input(ExoticRegistration.item("plate_cast_saturnite"), 16),
                input(CircuitRegistration.item(CircuitType.CONTROLLER_ADVANCED), 4)));
        dfc(list, "plsm.dfcstabilizer", "dfc_stabilizer", HbmFluids.STELLAR_FLUX, 4_000, List.of(
                input(weldedOsmiridium, 16), input(ExoticRegistration.item("wire_dense_schrabidate"), 16),
                input(controllerQuantum, 8)));
    }

    private static Input input(Item item, int count) {
        return item == null ? null : Input.of(new ItemStack(item), count);
    }

    private static void dfc(List<Recipe> list, String name, String outputId, HbmFluid fluid, int fluidAmount,
                            List<Input> inputs) {
        Item output = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, outputId));
        if (output == null || inputs.stream().anyMatch(java.util.Objects::isNull)) return;
        list.add(new Recipe(name, 50_000_000L, 1_200, 10_000_000L, List.copyOf(inputs), fluid, fluidAmount,
                new ItemStack(output), null));
    }

    /**
     * Exp1 plasma-forge recipes whose every input is a single concrete port item: the two
     * singularity conversions (original lines 63-70), six expensive-mode recipes (lines 73-111;
     * exheavyframe/exferroplating/explastic need ANY-group ingots and bronzetubes needs a fluid
     * output, so they stay out), {@code plsm.dfccore} (line 288) and the four AMS cores
     * (lines 299-306).
     */
    private static void addExp1Recipes(List<Recipe> list) {
        forge(list, "plsm.bhole", "singularity_bhole", 10_000_000L, 1_200, 10_000_000L,
                HbmFluids.STELLAR_FLUX, 16_000, List.of(input(byId("singularity_standard"), 1)));
        forge(list, "plsm.sparksing", "singularity_spark", 10_000_000L, 1_200, 10_000_000L,
                HbmFluids.ASCHRAB, 4_000, List.of(input(byId("singularity_standard"), 1),
                        input(byId("powder_spark_mix"), 24), input(byId("particle_sparkticle"), 1)));
        forge(list, "plsm.exsteelplating", "item_expensive_steel_plating", 1_000_000L, 40, 100_000L, null, 0,
                List.of(input(byId("plate_cast_steel"), 4), input(byId("plate_titanium"), 4), input(byId("bolt_steel"), 16)));
        forge(list, "plsm.excircuit", "item_expensive_circuit", 1_000_000L, 80, 100_000L,
                HbmFluids.SULFURIC_ACID, 1_000, List.of(input(CircuitRegistration.item(CircuitType.BASIC), 12),
                        input(CircuitRegistration.item(CircuitType.CAPACITOR), 8), input(byId("ingot_rubber"), 4)));
        forge(list, "plsm.exleadplating", "item_expensive_lead_plating", 1_000_000L, 80, 100_000L,
                HbmFluids.LUBRICANT, 1_000, List.of(input(byId("item_expensive_steel_plating"), 2),
                        input(byId("plate_cast_lead"), 8), input(byId("ingot_boron"), 2), input(byId("bolt_tungsten"), 32)));
        forge(list, "plsm.excomputer", "item_expensive_computer", 1_000_000L, 240, 100_000L,
                HbmFluids.PERFLUOROMETHYL, 2_000, List.of(input(byId("item_expensive_circuit"), 3),
                        input(CircuitRegistration.item(CircuitType.CONTROLLER), 4),
                        input(CircuitRegistration.item(CircuitType.CAPACITOR_BOARD), 4), input(byId("glass_quartz"), 8)));
        forge(list, "plsm.exgold", "item_expensive_gold_dust", 1_000_000L, 120, 100_000L, null, 0,
                List.of(input(byId("powder_gold"), 64), input(byId("powder_gold"), 64)));
        forge(list, "plsm.cmbtubes", "item_expensive_cmb_tubes", 12_500_000L, 6_000, 10_000_000L,
                HbmFluids.REFORMGAS, 4_000, List.of(input(byId("item_expensive_bronze_tubes"), 3),
                        input(byId("plate_cast_combine_steel"), 4), input(byId("powder_chlorophyte"), 12)));
        forge(list, "plsm.dfccore", "dfc_core", 50_000_000L, 12_000, 100_000_000L,
                HbmFluids.STELLAR_FLUX, 12_000, List.of(input(ExoticRegistration.item("plate_welded_osmiridium"), 16),
                        input(ExoticRegistration.item("wire_dense_dineutronium"), 16),
                        input(CircuitRegistration.item(CircuitType.CONTROLLER_QUANTUM), 12),
                        input(byId("singularity_spark"), 1), input(byId("powder_chlorophyte"), 64)));
        forge(list, "plsm.dfccoresing", "ams_core_sing", 50_000_000L, 1_200, 10_000_000L, null, 0,
                List.of(input(byId("singularity_standard"), 1), input(ExoticRegistration.item("wire_dense_schrabidate"), 16),
                        input(byId("plate_euphemium"), 16)));
        forge(list, "plsm.dfccorewormhole", "ams_core_wormhole", 50_000_000L, 1_200, 10_000_000L,
                HbmFluids.ASCHRAB, 16_000, List.of(input(byId("singularity_bhole"), 1),
                        input(ExoticRegistration.item("wire_dense_schrabidate"), 32), input(byId("plate_dineutronium"), 16)));
        forge(list, "plsm.dfccoreeoh", "ams_core_eyeofharmony", 50_000_000L, 1_200, 10_000_000L,
                HbmFluids.ASCHRAB, 16_000, List.of(input(byId("singularity_bhole"), 1),
                        input(ExoticRegistration.item("wire_dense_schrabidate"), 32), input(byId("plate_dalekanium"), 64),
                        input(byId("part_generic_hde"), 32)));
        forge(list, "plsm.dfccorespark", "ams_core_thingy", 50_000_000L, 1_200, 10_000_000L,
                HbmFluids.STELLAR_FLUX, 64_000, List.of(input(byId("singularity_spark"), 1),
                        input(ExoticRegistration.item("wire_dense_schrabidate"), 64),
                        input(ExoticRegistration.item("wire_dense_starmetal"), 64), input(byId("part_generic_hde"), 32),
                        input(byId("plate_dineutronium"), 64)));
    }

    private static void forge(List<Recipe> list, String name, String outputId, long ignition, int duration, long power,
                              @Nullable HbmFluid fluid, int fluidAmount, List<Input> inputs) {
        Item output = byId(outputId);
        if (output == null || inputs.stream().anyMatch(java.util.Objects::isNull)) return;
        list.add(new Recipe(name, ignition, duration, power, List.copyOf(inputs), fluid, fluidAmount,
                new ItemStack(output), null));
    }

    private static Item byId(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    /** {@code plsm.fusionvessel}: 6 + 3 + 2 stacks of components, four quantum circuits. */
    private static void addFusionVessel(List<Recipe> list) {
        Item component = FusionRegistration.FUSION_COMPONENT_ITEM.get();
        Item torus = FusionRegistration.FUSION_TORUS_ITEM.get();
        Item circuit = CircuitRegistration.item(CircuitType.QUANTUM);
        if (component == null || torus == null || circuit == null) return;
        List<Input> inputs = new ArrayList<>();
        for (int i = 0; i < 6; i++) inputs.add(Input.variant(0, 64));
        for (int i = 0; i < 3; i++) inputs.add(Input.variant(3, 64));
        for (int i = 0; i < 2; i++) inputs.add(Input.variant(2, 64));
        inputs.add(Input.of(new ItemStack(circuit), 4));
        list.add(new Recipe("plsm.fusionvessel", 3_000_000L, 1_200, 2_000_000L,
                List.copyOf(inputs), null, 0, new ItemStack(torus), null));
    }

    @Nullable
    public static Recipe byName(String name) {
        if (name == null || name.isEmpty() || "null".equals(name)) return null;
        for (Recipe recipe : all()) if (recipe.name().equals(name)) return recipe;
        return null;
    }

    /** Recipes of one autoswitch group, in declaration order. */
    public static List<Recipe> inGroup(@Nullable String group) {
        if (group == null) return List.of();
        List<Recipe> list = new ArrayList<>();
        for (Recipe recipe : all()) if (group.equals(recipe.group())) list.add(recipe);
        return list;
    }

    public static int indexOf(String name) {
        List<Recipe> all = all();
        for (int i = 0; i < all.size(); i++) if (all.get(i).name().equals(name)) return i;
        return -1;
    }

    public static String nameAt(int index) {
        List<Recipe> all = all();
        if (index < 0 || index >= all.size()) return "null";
        return all.get(index).name();
    }

    /// BOOSTERS ///

    /**
     * {@code TileEntityFusionPlasmaForge.boosters}, original order and values. The original ore
     * dictionary stacks map to the port items as {@code dust -> powder_*},
     * {@code dustTiny -> powder_*_tiny}, {@code nugget/billet/ingot -> same name}. Cobalt-60 and
     * strontium-90 nuggets, billets and ingots have no port item yet and are skipped.
     */
    public static List<Booster> boosters() {
        if (boosters != null) return boosters;
        List<Booster> list = new ArrayList<>();
        booster(list, "powder_co60", 200);          // CO60 dust
        booster(list, "powder_sr90_tiny", 40);      // SR90 dustTiny
        booster(list, "powder_sr90", 400);          // SR90 dust
        booster(list, "nugget_au198", 60);
        booster(list, "billet_au198", 360);
        booster(list, "ingot_au198", 600);
        booster(list, "powder_au198", 600);         // AU198 dust
        booster(list, "powder_i131_tiny", 60);      // I131 dustTiny
        booster(list, "powder_i131", 600);          // I131 dust
        booster(list, "powder_xe135_tiny", 60);     // XE135 dustTiny
        booster(list, "powder_xe135", 600);         // XE135 dust
        booster(list, "powder_cs137_tiny", 50);     // CS137 dustTiny
        booster(list, "powder_cs137", 500);         // CS137 dust
        booster(list, "powder_at209", 1_200);       // AT209 dust
        boosters = List.copyOf(list);
        return boosters;
    }

    private static void booster(List<Booster> list, String id, int ticks) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        if (item == null) return;
        list.add(new Booster(new ItemStack(item), ticks));
    }

    /** The original {@code boosters} lookup: the first matching entry, size ignored. */
    @Nullable
    public static Booster boosterFor(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Booster booster : boosters()) if (ItemStack.isSameItemSameTags(booster.stack(), stack)) return booster;
        return null;
    }

    public static int maxBooster() {
        int max = 0;
        for (Booster booster : boosters()) max = Math.max(max, booster.ticks());
        return max;
    }
}
