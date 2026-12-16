package com.hbm.port.machine.silex;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.material.waste.WasteLongClass;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.material.waste.WasteShortClass;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code com.hbm.inventory.recipes.SILEXRecipes}.
 *
 * <p>The table keeps the original entry order and values: {@code fluidProduced},
 * {@code fluidConsumed}, the {@code laserStrength} wavelength and the weighted outputs of every
 * recipe. Entries whose input or any output item is not ported are skipped and counted, never
 * partially transferred: the original would still drop the missing item.</p>
 *
 * <p>Ported and active: the uranium ingot recipe (also reached by uranium dust through
 * {@code forge:dusts/uranium -> forge:ingots/uranium}), plutonium mix, americium mix, plutonium
 * ingot (also through plutonium dust), lapis lazuli, and the four long-lived waste recipes whose
 * outputs exist (U-235, U-233, thorium and neptunium). The four tiny waste families translate to
 * their normal counterparts with the original {@code fluidProduced / 900 * 100} rule, so those
 * four recipes also accept the tiny items.</p>
 *
 * <p>The two fluid translations of the original {@code itemTranslation} are kept natively:
 * {@code UF6} behaves as the uranium ingot recipe and {@code PUF6} as the plutonium ingot recipe.
 * {@code DEATH}, {@code VITRIOL} and {@code REDMUD} are registered fluid types since the
 * fluid-table slice, so their three recipes are active; the {@code FULLERENE} recipe is
 * active since the oreproc2 slice registered {@code ash_fullerene} (the port's flattened
 * id for the original {@code powder_ash} FULLERENE variant). All 255
 * {@code rbmk_pellet_*} recipes are skipped because the port has no RBMK pellets yet; they are
 * accounted for by {@link #SKIPPED_RBMK_RECIPES}.</p>
 */
public final class SilexRecipes {
    /** Recipes in the original {@code register()} body: 13 base + 24 waste + 3 extra. */
    public static final int ENUMERATED_RECIPES = 40;
    /** The five iterations of the original RBMK loop, 51 entries each. */
    public static final int SKIPPED_RBMK_RECIPES = 255;
    /** {@link #ENUMERATED_RECIPES} + {@link #SKIPPED_RBMK_RECIPES}. */
    public static final int ORIGINAL_RECIPES = ENUMERATED_RECIPES + SKIPPED_RBMK_RECIPES;
    /** {@code TileEntitySILEX.processTime}. */
    public static final int PROCESS_TIME = 100;
    /** The original {@code recipeIndex += PRIME} selector step. */
    public static final int PRIME = 137;

    /** One weighted output; the original {@code WeightedRandomObject}. */
    public record WeightedOutput(ItemStack stack, int weight) { }

    public record Entry(SilexKey key, SilexRecipe recipe) { }

    public static final class SilexRecipe {
        public final int fluidProduced;
        public final int fluidConsumed;
        public final FelWavelength laserStrength;
        public final List<WeightedOutput> outputs;

        public SilexRecipe(int fluidProduced, int fluidConsumed, FelWavelength laserStrength) {
            this.fluidProduced = fluidProduced;
            this.fluidConsumed = fluidConsumed;
            this.laserStrength = laserStrength;
            this.outputs = new ArrayList<>();
        }

        private SilexRecipe addOut(Item item, int count, int weight) {
            this.outputs.add(new WeightedOutput(new ItemStack(item, count), weight));
            return this;
        }

        public int totalWeight() {
            int total = 0;
            for (WeightedOutput output : this.outputs) total += output.weight();
            return total;
        }

        /** The original weighted pick: {@code index} is reduced into the total weight. */
        public ItemStack pick(int index) {
            int total = Math.max(this.totalWeight(), 1);
            int cursor = Math.floorMod(index, total);
            int weight = 0;
            for (WeightedOutput output : this.outputs) {
                weight += output.weight();
                if (cursor < weight) return output.stack().copy();
            }
            return ItemStack.EMPTY;
        }

        /** The {@code tinyWasteTranslation} recipe: {@code (fluidProduced / 900) * 100}. */
        public SilexRecipe tiny() {
            SilexRecipe tiny = new SilexRecipe((this.fluidProduced / 900) * 100, this.fluidConsumed, this.laserStrength);
            tiny.outputs.addAll(this.outputs);
            return tiny;
        }
    }

    /** A pre-resolution output row; {@code count} is the stack size, {@code weight} the pick weight. */
    private record Out(String id, int count, int weight) {
        Out(String id, int weight) {
            this(id, 1, weight);
        }
    }

    /** A {@code dictTranslation} row: an item in {@code from} is looked up as an item in {@code to}. */
    private record DictTranslation(TagKey<Item> from, TagKey<Item> to) { }

    private static final List<Entry> RECIPES = new ArrayList<>();
    private static final Map<Item, Item> TINY_WASTE = new LinkedHashMap<>();
    private static final Map<HbmFluid, Item> FLUID_TRANSLATION = new LinkedHashMap<>();
    private static final List<DictTranslation> DICT_TRANSLATIONS = new ArrayList<>();
    private static final Map<String, Integer> SKIPPED = new TreeMap<>();
    private static int skippedCount;
    private static boolean built;

    private SilexRecipes() { }

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(id));
    }

    /** Resolves an original {@code ModItems}/{@code ModBlocks} item id; {@code null} when unported. */
    public static Item item(String id) {
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(HbmPort.MOD_ID, id);
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == Items.AIR ? null : item;
    }

    /** Builds the table once, after the item and fluid registries are frozen. */
    public static synchronized void build() {
        if (built) return;
        built = true;

        FLUID_TRANSLATION.put(HbmFluids.UF6, itemOrNull("ingot_uranium"));
        FLUID_TRANSLATION.put(HbmFluids.PUF6, itemOrNull("ingot_plutonium"));
        FLUID_TRANSLATION.values().removeIf(java.util.Objects::isNull);

        DICT_TRANSLATIONS.add(new DictTranslation(tag("forge:dusts/uranium"), tag("forge:ingots/uranium")));
        DICT_TRANSLATIONS.add(new DictTranslation(tag("forge:dusts/plutonium"), tag("forge:ingots/plutonium")));

        for (WasteLongClass type : WasteLongClass.values()) {
            addTiny(WasteRegistration.LONG_TINY, WasteRegistration.LONG, type);
            addTiny(WasteRegistration.LONG_DEPLETED_TINY, WasteRegistration.LONG_DEPLETED, type);
        }
        for (WasteShortClass type : WasteShortClass.values()) {
            addTiny(WasteRegistration.SHORT_TINY, WasteRegistration.SHORT, type);
            addTiny(WasteRegistration.SHORT_DEPLETED_TINY, WasteRegistration.SHORT_DEPLETED, type);
        }

        /// BASE TABLE, original lines 36..118. ///

        add("ingot_uranium", 900, 100, FelWavelength.VISIBLE, "no unported item", new Out("nugget_u235", 1),
                new Out("nugget_u238", 11));
        add("ingot_pu_mix", 900, 100, FelWavelength.VISIBLE, "no unported item", new Out("nugget_pu239", 6),
                new Out("nugget_pu240", 3));
        add("ingot_am_mix", 900, 100, FelWavelength.VISIBLE, "no unported item", new Out("nugget_am241", 3),
                new Out("nugget_am242", 6));
        add("ingot_plutonium", 900, 100, FelWavelength.VISIBLE, "no unported item", new Out("nugget_pu238", 3),
                new Out("nugget_pu239", 4), new Out("nugget_pu240", 2));
        add("ingot_schraranium", 900, 100, FelWavelength.VISIBLE, "schraranium/australium/tikite/trixite items",
                new Out("nugget_schrabidium", 4), new Out("nugget_uranium", 3), new Out("nugget_neptunium", 2));
        add("ingot_australium", 900, 100, FelWavelength.VISIBLE, "schraranium/australium/tikite/trixite items",
                new Out("nugget_australium_lesser", 5), new Out("nugget_australium_greater", 1));
        add("crystal_schraranium", 900, 100, FelWavelength.UV, "schraranium/australium/tikite/trixite items",
                new Out("nugget_schrabidium", 5), new Out("nugget_uranium", 2), new Out("nugget_neptunium", 2));
        add("ore_tikite", 900, 100, FelWavelength.UV, "schraranium/australium/tikite/trixite items",
                new Out("powder_plutonium", 2), new Out("powder_cobalt", 3), new Out("powder_niobium", 3),
                new Out("powder_nitan_mix", 2));
        add("crystal_trixite", 1200, 100, FelWavelength.UV, "schraranium/australium/tikite/trixite items",
                new Out("powder_plutonium", 2), new Out("powder_cobalt", 3), new Out("powder_niobium", 3),
                new Out("powder_nitan_mix", 1), new Out("powder_spark_mix", 1));
        addVanilla("minecraft:lapis_lazuli", 100, 100, FelWavelength.IR, "no unported item", new Out("sulfur", 4),
                new Out("powder_aluminium", 3), new Out("powder_cobalt", 3));
        addFluid("DEATH", 1000, 1000, FelWavelength.DRX, "unported fluids (DEATH/VITRIOL/REDMUD/FULLERENE)",
                new Out("powder_impure_osmiridium", 1));
        addFluid("VITRIOL", 1000, 300, FelWavelength.IR, "unported fluids (DEATH/VITRIOL/REDMUD/FULLERENE)",
                new Out("powder_bromine", 5), new Out("powder_iodine", 5), new Out("powder_iron", 5),
                new Out("sulfur", 15));
        addFluid("REDMUD", 300, 50, FelWavelength.VISIBLE, "unported fluids (DEATH/VITRIOL/REDMUD/FULLERENE)",
                new Out("powder_aluminium", 10), new Out("powder_neodymium_tiny", 3, 5),
                new Out("powder_boron_tiny", 3, 5), new Out("nugget_zirconium", 5), new Out("powder_iron", 20),
                new Out("powder_titanium", 15), new Out("powder_sodium", 10));

        /// WASTE TABLE, original lines 477..649. ///

        addWasteLong(WasteLongClass.URANIUM235, 900, 100, FelWavelength.IR, new Out("nugget_neptunium", 20),
                new Out("nugget_pu239", 45), new Out("nugget_pu240", 20), new Out("nugget_technetium", 15));
        addWasteLong(WasteLongClass.URANIUM233, 900, 100, FelWavelength.IR, new Out("nugget_u235", 15),
                new Out("nugget_neptunium", 25), new Out("nugget_pu239", 45), new Out("nugget_technetium", 15));
        addWasteLong(WasteLongClass.THORIUM, 900, 100, FelWavelength.IR, new Out("nugget_u233", 40),
                new Out("nugget_u235", 35), new Out("nuclear_waste_tiny", 25));
        addWasteLong(WasteLongClass.NEPTUNIUM, 900, 100, FelWavelength.IR, new Out("nugget_u238", 15),
                new Out("nugget_pu239", 40), new Out("nugget_pu240", 15), new Out("nugget_technetium", 15),
                new Out("nuclear_waste_tiny", 15));
        addWasteLong(WasteLongClass.SCHRABIDIUM, 900, 100, FelWavelength.IR, "missing tiny dusts and solinium/euphemium/gh336",
                new Out("nugget_solinium", 25), new Out("nugget_euphemium", 18), new Out("nugget_gh336", 16),
                new Out("nugget_tantalium", 8), new Out("powder_neodymium_tiny", 8), new Out("nuclear_waste_tiny", 25));

        addWasteLongDepleted(WasteLongClass.URANIUM235, new Out("nugget_lead", 65), new Out("nugget_bismuth", 20),
                new Out("dust_tiny", 15));
        addWasteLongDepleted(WasteLongClass.URANIUM233, new Out("nugget_lead", 60), new Out("nugget_bismuth", 25),
                new Out("dust_tiny", 15));
        addWasteLongDepleted(WasteLongClass.THORIUM, new Out("nugget_lead", 35), new Out("nugget_bismuth", 40),
                new Out("dust_tiny", 15), new Out("nuclear_waste_tiny", 10));
        addWasteLongDepleted(WasteLongClass.NEPTUNIUM, new Out("nugget_u238", 16), new Out("nugget_lead", 55),
                new Out("dust_tiny", 20), new Out("nuclear_waste_tiny", 9));
        addWasteLongDepleted(WasteLongClass.SCHRABIDIUM, new Out("nugget_solinium", 20),
                new Out("nugget_euphemium", 18), new Out("nugget_gh336", 15), new Out("nugget_tantalium", 8),
                new Out("powder_neodymium_tiny", 8), new Out("nuclear_waste_tiny", 31));

        addWasteShort(WasteShortClass.URANIUM235, new Out("nugget_pu238", 12), new Out("powder_sr90_tiny", 10),
                new Out("powder_i131_tiny", 10), new Out("powder_cs137_tiny", 12), new Out("nuclear_waste_tiny", 56));
        addWasteShort(WasteShortClass.URANIUM233, new Out("nugget_pu238", 4), new Out("powder_sr90_tiny", 12),
                new Out("powder_i131_tiny", 10), new Out("powder_cs137_tiny", 14), new Out("nuclear_waste_tiny", 60));
        addWasteShort(WasteShortClass.PLUTONIUM239, new Out("nugget_pu240", 10), new Out("nugget_pu241", 25),
                new Out("powder_sr90_tiny", 2), new Out("powder_i131_tiny", 5), new Out("powder_cs137_tiny", 6),
                new Out("nuclear_waste_tiny", 52));
        addWasteShort(WasteShortClass.PLUTONIUM240, new Out("nugget_pu241", 15), new Out("nugget_neptunium", 5),
                new Out("powder_sr90_tiny", 2), new Out("powder_i131_tiny", 5), new Out("powder_cs137_tiny", 7),
                new Out("nuclear_waste_tiny", 66));
        addWasteShort(WasteShortClass.PLUTONIUM241, new Out("nugget_am241", 25), new Out("nugget_am242", 35),
                new Out("nugget_technetium", 5), new Out("powder_i131_tiny", 3), new Out("powder_cs137_tiny", 7),
                new Out("nuclear_waste_tiny", 25));
        addWasteShort(WasteShortClass.NEPTUNIUM, new Out("nugget_pu238", 40), new Out("powder_sr90_tiny", 7),
                new Out("powder_i131_tiny", 5), new Out("powder_cs137_tiny", 8), new Out("nuclear_waste_tiny", 40));
        addWasteShort(WasteShortClass.SCHRABIDIUM, new Out("nugget_pb209", 7), new Out("nugget_au198", 7),
                new Out("powder_cs137_tiny", 5), new Out("powder_i131_tiny", 5), new Out("nuclear_waste_tiny", 76));

        addWasteShortDepleted(WasteShortClass.URANIUM235, new Out("nugget_zirconium", 10), new Out("dust_tiny", 32),
                new Out("nugget_lead", 22), new Out("nugget_u238", 5), new Out("nugget_bismuth", 15),
                new Out("nuclear_waste_tiny", 16));
        addWasteShortDepleted(WasteShortClass.URANIUM233, new Out("nugget_zirconium", 12), new Out("dust_tiny", 34),
                new Out("nugget_lead", 13), new Out("nugget_u238", 2), new Out("nugget_bismuth", 10),
                new Out("nuclear_waste_tiny", 29));
        addWasteShortDepleted(WasteShortClass.PLUTONIUM239, new Out("nugget_zirconium", 2), new Out("dust_tiny", 16),
                new Out("nugget_lead", 40), new Out("nugget_u238", 3), new Out("nuclear_waste_tiny", 39));
        addWasteShortDepleted(WasteShortClass.PLUTONIUM240, new Out("nugget_zirconium", 2), new Out("dust_tiny", 22),
                new Out("nugget_bismuth", 20), new Out("nugget_lead", 17), new Out("nugget_u238", 3),
                new Out("nuclear_waste_tiny", 36));
        addWasteShortDepleted(WasteShortClass.PLUTONIUM241, new Out("nugget_bismuth", 60), new Out("dust_tiny", 20),
                new Out("nugget_lead", 15), new Out("nuclear_waste_tiny", 5));
        addWasteShortDepleted(WasteShortClass.NEPTUNIUM, new Out("nugget_zirconium", 7), new Out("dust_tiny", 29),
                new Out("nugget_u238", 2), new Out("nugget_lead", 45), new Out("nuclear_waste_tiny", 17));
        addWasteShortDepleted(WasteShortClass.SCHRABIDIUM, new Out("nugget_bismuth", 7), new Out("nugget_mercury", 12),
                new Out("powder_cerium_tiny", 14), new Out("powder_lanthanium_tiny", 15), new Out("dust_tiny", 20),
                new Out("nuclear_waste_tiny", 32));

        /// REMAINING ORIGINAL ENTRIES, lines 651..668. ///

        addVanilla("minecraft:gravel", 1000, 250, FelWavelength.VISIBLE, "missing powder_boron/powder_lithium",
                new Out("minecraft:flint", 80), new Out("powder_boron", 5), new Out("powder_lithium", 10),
                new Out("fluorite", 5));
        add("fallout", 900, 100, FelWavelength.VISIBLE, "missing fallout item", new Out("dust_tiny", 90),
                new Out("nugget_co60", 2), new Out("powder_sr90_tiny", 3), new Out("powder_i131_tiny", 1),
                new Out("powder_cs137_tiny", 3), new Out("nugget_au198", 1));
        addFluid("FULLERENE", 1000, 1000, FelWavelength.VISIBLE, "unported fluids (DEATH/VITRIOL/REDMUD/FULLERENE)",
                new Out("ash_fullerene", 1));

        // The 255 RBMK pellet recipes (51 entries x 5 damage states) are skipped: no rbmk_pellet_* item exists.
    }

    private static Item itemOrNull(String id) {
        return item(id);
    }

    private static void addTiny(Map<?, ?> tiny, Map<?, ?> normal, Object type) {
        Item tinyItem = resolve(tiny, type);
        Item normalItem = resolve(normal, type);
        if (tinyItem == null || normalItem == null) return;
        TINY_WASTE.put(tinyItem, normalItem);
    }

    /** Resolves a {@code RegistryObject<Item>} from a waste family map. */
    private static Item resolve(Map<?, ?> family, Object type) {
        Object entry = family.get(type);
        if (!(entry instanceof net.minecraftforge.registries.RegistryObject<?> object)) return null;
        return object.get() instanceof Item item ? item : null;
    }

    private static void add(String input, int produced, int consumed, FelWavelength mode, String reason, Out... outputs) {
        add(item(input), input, produced, consumed, mode, reason, outputs);
    }

    private static void addVanilla(String input, int produced, int consumed, FelWavelength mode, String reason, Out... outputs) {
        add(input.contains(":") ? item(input) : item("minecraft:" + input), input, produced, consumed, mode, reason, outputs);
    }

    private static void addFluid(String fluidName, int produced, int consumed, FelWavelength mode, String reason, Out... outputs) {
        HbmFluid fluid = HbmFluids.fromName(fluidName);
        if (fluid.isNone()) {
            skip(reason);
            return;
        }
        add(SilexKey.fluid(fluid), fluidName, produced, consumed, mode, reason, outputs);
    }

    private static void addWasteLong(WasteLongClass type, int produced, int consumed, FelWavelength mode, Out... outputs) {
        addWaste(WasteRegistration.LONG, type, produced, consumed, mode, outputs);
    }

    private static void addWasteLong(WasteLongClass type, int produced, int consumed, FelWavelength mode, String reason, Out... outputs) {
        addWaste(WasteRegistration.LONG, type, produced, consumed, mode, reason, outputs);
    }

    private static void addWasteLongDepleted(WasteLongClass type, Out... outputs) {
        addWaste(WasteRegistration.LONG_DEPLETED, type, "missing dust_tiny", outputs);
    }

    private static void addWasteShort(WasteShortClass type, Out... outputs) {
        addWaste(WasteRegistration.SHORT, type, "missing tiny fission powders", outputs);
    }

    private static void addWasteShortDepleted(WasteShortClass type, Out... outputs) {
        addWaste(WasteRegistration.SHORT_DEPLETED, type, "missing dust_tiny", outputs);
    }

    private static void addWaste(Map<?, ?> family, Object type, int produced, int consumed, FelWavelength mode, Out... outputs) {
        addWaste(family, type, produced, consumed, mode, "missing tiny fission powders", outputs);
    }

    private static void addWaste(Map<?, ?> family, Object type, String reason, Out... outputs) {
        addWaste(family, type, 900, 100, FelWavelength.IR, reason, outputs);
    }

    private static void addWaste(Map<?, ?> family, Object type, int produced, int consumed, FelWavelength mode,
            String reason, Out... outputs) {
        add(resolve(family, type), String.valueOf(type), produced, consumed, mode, reason, outputs);
    }

    /** Resolves one row and either adds it or records the skip reason. */
    private static void add(Item input, String label, int produced, int consumed, FelWavelength mode, String reason, Out... outputs) {
        if (input == null) {
            skip(reason);
            return;
        }
        SilexKey key = SilexKey.item(new ItemStack(input));
        add(key, label, produced, consumed, mode, reason, outputs);
    }

    private static void add(SilexKey key, String label, int produced, int consumed, FelWavelength mode,
            String reason, Out... outputs) {
        SilexRecipe recipe = new SilexRecipe(produced, consumed, mode);
        for (Out output : outputs) {
            Item item = item(output.id);
            if (item == null) {
                skip(reason);
                return;
            }
            recipe.addOut(item, output.count, output.weight);
        }
        RECIPES.add(new Entry(key, recipe));
    }

    private static void skip(String reason) {
        skippedCount++;
        SKIPPED.merge(reason, 1, Integer::sum);
    }

    /// LOOKUPS ///

    /** {@code SILEXRecipes.getOutput(ItemStack)} including the dict and tiny-waste translations. */
    public static SilexRecipe getOutput(ItemStack stack) {
        build();
        if (stack == null || stack.isEmpty()) return null;

        SilexRecipe direct = find(SilexKey.item(stack));
        if (direct != null) return direct;

        for (DictTranslation translation : DICT_TRANSLATIONS) {
            if (!stack.is(translation.from)) continue;
            for (Entry entry : RECIPES) {
                if (entry.key.isFluid()) continue;
                if (entry.key.stack().is(translation.to)) return entry.recipe;
            }
        }

        Item normal = TINY_WASTE.get(stack.getItem());
        if (normal != null) {
            SilexRecipe base = getOutput(new ItemStack(normal));
            if (base != null) return base.tiny();
        }
        return null;
    }

    /** {@code SILEXRecipes.getOutput} for a {@code fluid_icon} of this tank fluid. */
    public static SilexRecipe getOutputFluid(HbmFluid fluid) {
        build();
        Item translated = FLUID_TRANSLATION.get(fluid);
        return translated == null ? null : getOutput(new ItemStack(translated));
    }

    /** Whether the fluid can be loaded into the internal buffer, original {@code fluidConversion} included. */
    public static boolean isProcessableFluid(HbmFluid fluid) {
        return getOutputFluid(fluid) != null;
    }

    private static SilexRecipe find(SilexKey key) {
        for (Entry entry : RECIPES) if (entry.key.sameAs(key)) return entry.recipe;
        return null;
    }

    public static List<Entry> entries() {
        build();
        return List.copyOf(RECIPES);
    }

    public static List<Entry> portedRecipes() {
        return entries();
    }

    public static int portedCount() {
        return entries().size();
    }

    public static int skippedCount() {
        build();
        return skippedCount + SKIPPED_RBMK_RECIPES;
    }

    public static int examinedCount() {
        build();
        return RECIPES.size() + skippedCount;
    }

    /** Skip reasons with their counts, sorted; the RBMK category is added from its constant. */
    public static Map<String, Integer> skippedReasons() {
        build();
        Map<String, Integer> all = new TreeMap<>(SKIPPED);
        all.merge("no rbmk_pellet_* items (255 original RBMK recipes)", SKIPPED_RBMK_RECIPES, Integer::sum);
        return all;
    }

    public static Map<HbmFluid, Item> fluidTranslations() {
        build();
        return Map.copyOf(FLUID_TRANSLATION);
    }

    public static List<DictTranslation> dictTranslations() {
        build();
        return List.copyOf(DICT_TRANSLATIONS);
    }

    public static Map<Item, Item> tinyWasteTranslations() {
        build();
        return Map.copyOf(TINY_WASTE);
    }

    /** The {@code progressSpeed} formula of {@code TileEntitySILEX.process}. */
    public static int progressSpeed(FelWavelength mode, FelWavelength recipeStrength) {
        return (int) Math.pow(2D, mode.ordinal() - recipeStrength.ordinal() + 1) / 2;
    }
}
