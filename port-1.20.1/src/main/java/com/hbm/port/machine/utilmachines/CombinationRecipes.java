package com.hbm.port.machine.utilmachines;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;

/**
 * Port of {@code com.hbm.inventory.recipes.CombinationRecipes.registerDefaults}.
 *
 * <p>The original table is a {@code HashMap<Object, Pair<ItemStack, FluidStack>>} keyed by either a
 * {@code ComparableStack} or an ore-dictionary string. This port keeps the same two kinds of key as
 * an ordered list of {@link CombinationRecipe}: single-item entries are matched first, tag entries
 * ("ore dictionary strings") afterwards, exactly the two passes of {@code getOutput}.</p>
 *
 * <p>Every entry whose items exist in the port is transferred with the original amounts. The
 * entries that are not transferred are listed in {@code merge/utilmachines/NOTES.md}: the three
 * {@code ModItems.briquette} entries, the three non-crude {@code oil_tar} subtypes and the thirty
 * bedrock-ore roast entries, all of which need an item the port does not have. The sodalite entry
 * joined the table in the recipes2b slice, once {@code gem_sodalite} was registered.</p>
 */
public final class CombinationRecipes {
    private static final List<CombinationRecipe> RECIPES = build();

    private CombinationRecipes() { }

    public static List<CombinationRecipe> all() { return RECIPES; }
    public static int count() { return RECIPES.size(); }

    /** {@code CombinationRecipes.getOutput}: exact item entries first, then tag entries. */
    @Nullable public static CombinationRecipe find(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (CombinationRecipe recipe : RECIPES) if (recipe.exact() && recipe.input().test(stack)) return recipe;
        for (CombinationRecipe recipe : RECIPES) if (!recipe.exact() && recipe.input().test(stack)) return recipe;
        return null;
    }

    private static List<CombinationRecipe> build() {
        List<CombinationRecipe> recipes = new ArrayList<>(16);

        // Direct items, in the original registerDefaults order.
        recipes.add(exact(item("powder_chlorocalcite"), stack(item("powder_calcium")), HbmFluids.CHLORINE, 250));
        recipes.add(exact(item("powder_molysite"), new ItemStack(Items.IRON_INGOT), HbmFluids.CHLORINE, 250));
        recipes.add(exact(item("crystal_cinnebar"), new ItemStack(HbmPort.SULFUR.get()), HbmFluids.MERCURY, 100));
        recipes.add(exact(Items.GLOWSTONE_DUST, new ItemStack(HbmPort.SULFUR.get()), HbmFluids.CHLORINE, 100));
        recipes.add(exact(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(HbmPort.MOD_ID, "gem_sodalite")),
                stack(item("powder_sodium")), HbmFluids.CHLORINE, 100));
        recipes.add(exact(HbmPort.CHUNK_CRYOLITE.get(), new ItemStack(HbmPort.POWDER_ALUMINIUM.get()), HbmFluids.LYE, 150));
        recipes.add(exact(item("powder_sodium"), ItemStack.EMPTY, HbmFluids.SODIUM, 100));
        recipes.add(exact(item("powder_limestone"), stack(item("powder_calcium")), HbmFluids.CARBONDIOXIDE, 50));
        recipes.add(exact(OilRegistration.OIL_TAR.get(), new ItemStack(PyroCokerRegistration.COKE_PETROLEUM.get()), null, 0));
        recipes.add(exact(Items.SUGAR_CANE, new ItemStack(Items.SUGAR, 2), HbmFluids.ETHANOL, 50));
        recipes.add(exact(Blocks.CLAY.asItem(), new ItemStack(Blocks.BRICKS), null, 0));

        // Ore-dictionary keys of the original, as item tags.
        recipes.add(tag(forge("gems/coal"), new ItemStack(PyroCokerRegistration.COKE_COAL.get()), HbmFluids.COALCREOSOTE, 100));
        recipes.add(tag(forge("dusts/coal"), new ItemStack(PyroCokerRegistration.COKE_COAL.get()), HbmFluids.COALCREOSOTE, 100));
        recipes.add(tag(forge("gems/lignite"), new ItemStack(PyroCokerRegistration.COKE_LIGNITE.get()), HbmFluids.COALCREOSOTE, 50));
        recipes.add(tag(forge("dusts/lignite"), new ItemStack(PyroCokerRegistration.COKE_LIGNITE.get()), HbmFluids.COALCREOSOTE, 50));
        recipes.add(tag(ItemTags.LOGS, new ItemStack(Items.CHARCOAL), HbmFluids.WOODOIL, 250));
        recipes.add(tag(ItemTags.SAPLINGS, new ItemStack(HbmPort.ASH_WOOD.get()), HbmFluids.WOODOIL, 50));

        return List.copyOf(recipes);
    }

    private static CombinationRecipe exact(Item item, ItemStack output, @Nullable HbmFluid fluid, int amount) {
        return new CombinationRecipe(Ingredient.of(item), true, output, fluid, amount);
    }

    private static CombinationRecipe tag(TagKey<Item> tag, ItemStack output, @Nullable HbmFluid fluid, int amount) {
        return new CombinationRecipe(Ingredient.of(tag), false, output, fluid, amount);
    }

    private static TagKey<Item> forge(String path) {
        return ItemTags.create(new ResourceLocation("forge", path));
    }

    private static Item item(String name) {
        Item item = MissingItemsRegistration.item(name);
        if (item == null) throw new IllegalStateException("Combination recipe needs the missing item " + name);
        return item;
    }

    private static ItemStack stack(Item item) { return new ItemStack(item); }
}
