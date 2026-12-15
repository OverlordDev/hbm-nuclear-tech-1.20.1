package com.hbm.port.machine.cyclotron;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Port of {@code com.hbm.inventory.recipes.CyclotronRecipes}.
 *
 * <p>The original is a {@code HashMap<Pair<ComparableStack, AStack>, Pair<ItemStack, Integer>>}:
 * the key is (particle, target) and the value is (output, antimatter). This port keeps one ordered
 * entry per original {@code makeRecipe} line, with the same antimatter values, and matches the
 * target with the 1.20 {@link Ingredient} that stands in for the original ore dictionary name.
 * Every entry consumes exactly one particle and one target, as in {@code process()}.</p>
 *
 * <p>Ore-dictionary names are translated to the single{HBM item registered under that name when
 * no Forge tag exists ({@code dustIron -> hbm:powder_iron}) and to the {@code forge:dusts/*} tag
 * when one does, which is the 1.20 equivalent of the ore name. Recipes whose particle or target is
 * not ported are skipped and counted, never partially transferred.</p>
 */
public final class CyclotronRecipes {
    /** The 42 {@code makeRecipe} calls of the original {@code registerDefaults}. */
    public static final int ENUMERATED_RECIPES = 42;

    /** One ported recipe: particle, target, output and the antimatter added to the AMAT tank. */
    public record Entry(Item particle, Ingredient target, ItemStack output, int antimatter) { }

    /** The {@code getOutput} pair: a copy of the output plus the antimatter value. */
    public record Result(ItemStack output, int antimatter) { }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final Map<String, Integer> SKIPPED = new TreeMap<>();
    private static int skippedCount;
    private static boolean built;

    private CyclotronRecipes() { }

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(id));
    }

    /** Resolves an original {@code ModItems} id; {@code null} when unported. */
    @Nullable public static Item item(String id) {
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(HbmPort.MOD_ID, id);
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == Items.AIR ? null : item;
    }

    /** Builds the table once, after the item registry is frozen. */
    public static synchronized void build() {
        if (built) return;
        built = true;

        /// LITHIUM ///  (original liA = 50; recipes2b ports the series now that part_lithium exists)
        addItem("part_lithium", "powder_lithium", "powder_beryllium", 50);
        addTag("part_lithium", "forge:dusts/beryllium", "powder_boron", 50);
        addItem("part_lithium", "powder_boron", "powder_coal", 50);
        addItem("part_lithium", "powder_quartz", "powder_fire", 50);
        // dustPhosphorus target: the port has no powder_phosphorus item or dust tag.
        skip("dustPhosphorus", 1);
        addItem("part_lithium", "powder_iron", "powder_cobalt", 50);
        addItem("part_lithium", "powder_strontium", "powder_zirconium", 50);
        addTag("part_lithium", "forge:dusts/gold", "ingot_mercury", 50);
        addItem("part_lithium", "powder_polonium", "powder_astatine", 50);
        addItem("part_lithium", "powder_lanthanium", "powder_cerium", 50);
        addItem("part_lithium", "powder_actinium", "powder_thorium", 50);
        addTag("part_lithium", "forge:dusts/uranium", "powder_neptunium", 50);
        addTag("part_lithium", "forge:dusts/neptunium", "powder_plutonium", 50);

        /// BERYLLIUM ///  (original liA = 25)
        addItem("part_beryllium", "powder_lithium", "powder_boron", 25);
        addItem("part_beryllium", "powder_quartz", "sulfur", 25);
        addTag("part_beryllium", "forge:dusts/titanium", "powder_iron", 25);
        addTag("part_beryllium", "forge:dusts/cobalt", "powder_copper", 25);
        addItem("part_beryllium", "powder_strontium", "powder_niobium", 25);
        addItem("part_beryllium", "powder_cerium", "powder_neodymium", 25);
        addTag("part_beryllium", "forge:dusts/thorium", "powder_uranium", 25);

        /// CARBON ///  (original caA = 10)
        addItem("part_carbon", "powder_boron", "powder_aluminium", 10);
        addTag("part_carbon", "forge:dusts/sulfur", "powder_titanium", 10);
        addTag("part_carbon", "forge:dusts/titanium", "powder_cobalt", 10);
        addItem("part_carbon", "powder_caesium", "powder_lanthanium", 10);
        addItem("part_carbon", "powder_neodymium", "powder_gold", 10);
        addItem("part_carbon", "ingot_mercury", "powder_polonium", 10);
        addTag("part_carbon", "forge:dusts/lead", "powder_ra226", 10);
        addItem("part_carbon", "powder_astatine", "powder_actinium", 10);

        /// COPPER ///  (original coA = 15)
        addTag("part_copper", "forge:dusts/beryllium", "powder_quartz", 15);
        addTag("part_copper", "forge:dusts/coal", "powder_bromine", 15);
        addTag("part_copper", "forge:dusts/titanium", "powder_strontium", 15);
        addItem("part_copper", "powder_iron", "powder_niobium", 15);
        addItem("part_copper", "powder_bromine", "powder_iodine", 15);
        addItem("part_copper", "powder_strontium", "powder_neodymium", 15);
        addItem("part_copper", "powder_niobium", "powder_caesium", 15);
        addItem("part_copper", "powder_iodine", "powder_polonium", 15);
        addItem("part_copper", "powder_caesium", "powder_actinium", 15);
        addTag("part_copper", "forge:dusts/gold", "powder_uranium", 15);

        /// PLUTONIUM ///  (original plA = 100)
        addTag("part_plutonium", "forge:dusts/plutonium", "powder_tennessine", 100);
        addItem("part_plutonium", "powder_tennessine", "powder_australium", 100);
        addItem("part_plutonium", "pellet_charged", "nugget_schrabidium", 1_000);

        /// SKIPPED: the phosphorus line (no powder_phosphorus item or dust tag in the port). ///
        skip("dustPhosphorus", 1);
    }

    private static void addItem(String particleId, String targetId, String outputId, int antimatter) {
        Item particle = item(particleId);
        Item target = item(targetId);
        Item output = item(outputId);
        if (particle == null) return;
        if (target == null) {
            skip(targetId, 1);
            return;
        }
        if (output == null) {
            skip(outputId, 1);
            return;
        }
        ENTRIES.add(new Entry(particle, Ingredient.of(target), new ItemStack(output), antimatter));
    }

    private static void addTag(String particleId, String tagId, String outputId, int antimatter) {
        Item particle = item(particleId);
        Item output = item(outputId);
        if (particle == null || output == null) {
            skip(particle == null ? particleId : outputId, 1);
            return;
        }
        ENTRIES.add(new Entry(particle, Ingredient.of(tag(tagId)), new ItemStack(output), antimatter));
    }

    private static void skip(String id, int count) {
        SKIPPED.merge(id, count, Integer::sum);
        skippedCount += count;
    }

    /** {@code CyclotronRecipes.getOutput(target, particle)}; {@code null} when nothing matches. */
    @Nullable public static Result getOutput(@Nullable ItemStack target, @Nullable ItemStack particle) {
        build();
        if (target == null || target.isEmpty() || particle == null || particle.isEmpty()) return null;
        for (Entry entry : ENTRIES) {
            if (!particle.is(entry.particle())) continue;
            if (!entry.target().test(target)) continue;
            return new Result(entry.output().copy(), entry.antimatter());
        }
        return null;
    }

    /** The {@code isItemValidForSlot} test for the three particle slots. */
    public static boolean isParticle(ItemStack stack) {
        build();
        if (stack.isEmpty()) return false;
        for (Entry entry : ENTRIES) if (stack.is(entry.particle())) return true;
        return false;
    }

    /** The {@code isItemValidForSlot} test for the three target slots. */
    public static boolean isTarget(ItemStack stack) {
        build();
        if (stack.isEmpty()) return false;
        for (Entry entry : ENTRIES) if (entry.target().test(stack)) return true;
        return false;
    }

    public static List<Entry> entries() {
        build();
        return List.copyOf(ENTRIES);
    }

    public static int portedCount() {
        build();
        return ENTRIES.size();
    }

    public static int examinedCount() {
        build();
        return ENTRIES.size() + skippedCount;
    }

    public static int skippedCount() {
        build();
        return skippedCount;
    }

    /** Skip reasons with their counts, sorted. */
    public static Map<String, Integer> skippedReasons() {
        build();
        return Map.copyOf(SKIPPED);
    }
}
