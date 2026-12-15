package com.hbm.port.block.legacy2;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of the two-input table in {@code com.hbm.inventory.recipes.BlastFurnaceRecipes}, used by
 * both legacy blast furnaces. Matching follows the original: either input order is accepted,
 * stack sizes are ignored, a {@code DictFrame} matches the four ore-dictionary forms
 * ingot/plate/gem/dust of its material and a string input is a single dictionary name.
 *
 * <p>Dictionary names map to the port's {@code forge:*} item tags, with explicit fall-backs for
 * original items that the port registers without a tag ({@code powder_iron} for {@code dustIron},
 * {@code plate_saturnite} for {@code plateSaturnite}); {@code nugget_schrabidium} is looked up by
 * id because the port has no schrabidium nugget tag. {@code oreIron} uses {@code forge:ores/iron}
 * (vanilla iron ores plus {@code hbm:ore_gneiss_iron}). Recipes whose output or required input item
 * does not exist in the port are omitted: W+nuggetSchrabidium works, while the meteorite recipes
 * (ingot_meteorite, meteorite swords) and the default-off LBSM recipe are not added.</p>
 */
public final class LegacyBlastRecipes {
    @FunctionalInterface
    private interface Matcher { boolean matches(ItemStack stack); }

    private record Recipe(Matcher first, Matcher second, ItemStack output) { }

    private static List<Recipe> recipes;
    private static boolean building;

    private LegacyBlastRecipes() { }

    private static Item findItem(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null || item == net.minecraft.world.item.Items.AIR ? null : item;
    }

    private static Matcher any(Matcher... matchers) {
        return stack -> {
            if (stack.isEmpty()) return false;
            for (Matcher matcher : matchers) if (matcher.matches(stack)) return true;
            return false;
        };
    }

    private static Matcher tag(String path) {
        TagKey<Item> key = TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
        return stack -> stack.is(key);
    }

    private static Matcher item(String id) {
        Item item = findItem(id);
        return item == null ? stack -> false : stack -> stack.is(item);
    }

    private static Matcher item(Item item) {
        return item == null ? stack -> false : stack -> stack.is(item);
    }

    /** {@code getRecipeStacks(DictFrame)}: ingot, plate, gem and dust forms of the material. */
    private static Matcher dict(String material) {
        return any(tag("ingots/" + material), tag("plates/" + material), tag("gems/" + material), tag("dusts/" + material));
    }

    /** {@code ComparableStack(ModItems.canister_full, 1, Fluids.GASOLINE.getID())}. */
    private static Matcher gasolineCanister() {
        return stack -> stack.is(ContainerRegistration.FLUID_CANISTER_FULL)
                && FluidContainerItem.getFluid(stack) == HbmFluids.GASOLINE;
    }

    private static void add(List<Recipe> list, Matcher first, Matcher second, String outputId, int count) {
        Item output = findItem(outputId);
        if (output == null) return;
        list.add(new Recipe(first, second, new ItemStack(output, count)));
    }

    private static List<Recipe> build() {
        List<Recipe> list = new ArrayList<>();
        Matcher iron = any(dict("iron"), item("powder_iron"));
        Matcher coal = dict("coal");
        Matcher coke = any(item("coke_coal"), item("coke_lignite"), item("coke_petroleum"));
        Matcher oreIron = tag("ores/iron");
        Matcher copper = dict("copper");
        Matcher redstone = dict("redstone");
        Matcher tungsten = dict("tungsten");
        Matcher steel = dict("steel");
        Matcher saturnite = any(dict("saturnite"), item("plate_saturnite"));
        Matcher cobalt = dict("cobalt");

        add(list, iron, coal, "ingot_steel", 1);
        add(list, iron, coke, "ingot_steel", 1);
        add(list, oreIron, coal, "ingot_steel", 2);
        add(list, oreIron, coke, "ingot_steel", 3);
        add(list, oreIron, item(HbmPort.POWDER_FLUX.get()), "ingot_steel", 3);
        add(list, copper, redstone, "ingot_red_copper", 2);
        add(list, gasolineCanister(), tag("slimeballs"), "canister_napalm", 1);
        add(list, tungsten, item("nugget_schrabidium"), "ingot_magnetized_tungsten", 1);
        add(list, steel, item("nugget_technetium"), "ingot_tcalloy", 1);
        add(list, tag("plates/gold"), item("plate_mixed"), "plate_paa", 2);
        // BIGMT + ingot_meteorite -> ingot_starmetal x2 is omitted: ingot_meteorite is not registered in the port.
        // CO + powder_meteorite -> ingot_meteorite and the meteorite sword recipes are omitted for the same reason.
        if (findItem("ingot_meteorite") != null) add(list, saturnite, item("ingot_meteorite"), "ingot_starmetal", 2);
        if (findItem("meteorite_sword_alloyed") != null) add(list, item("meteorite_sword_hardened"), cobalt, "meteorite_sword_alloyed", 1);
        return list;
    }

    private static List<Recipe> recipes() {
        if (recipes == null && !building) {
            building = true;
            try { recipes = build(); } finally { building = false; }
        }
        return recipes == null ? List.of() : recipes;
    }

    public static int recipeCount() { return recipes().size(); }

    /** {@code BlastFurnaceRecipes.getOutput}; returns {@link ItemStack#EMPTY} where the original returns null. */
    public static ItemStack getOutput(ItemStack in1, ItemStack in2) {
        if (in1 == null || in2 == null || in1.isEmpty() || in2.isEmpty()) return ItemStack.EMPTY;
        for (Recipe recipe : recipes()) {
            if (recipe.first().matches(in1) && recipe.second().matches(in2)
                    || recipe.second().matches(in1) && recipe.first().matches(in2)) return recipe.output().copy();
        }
        return ItemStack.EMPTY;
    }
}
