package com.hbm.port.machine.epresschamber;

import com.hbm.port.config.HbmConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.inventory.recipes.ExposureChamberRecipes}.
 *
 * <p>The original default table has four entries; the port keeps all four (the last two since
 * the oreproc2 slice):</p>
 *
 * <ul>
 *   <li>{@code particle_higgs + ingotUranium238 -> ingot_schrabidium} (original line 2);</li>
 *   <li>{@code particle_sparkticle + ingotSchrabidate -> ingot_dineutronium} (original line 4, the
 *       non-expensive branch; {@code enableExpensiveMode} defaults to {@code false}).</li>
 * </ul>
 *
 * <p>With expensive mode on ({@code HbmConfig.enableExpensiveMode()}), the sparkticle branch is
 * the original expensive one instead: {@code particle_sparkticle +
 * item_expensive_degenerate_matter -> ingot_dineutronium}, and the schrabidate ingredient no
 * longer matches, exactly as in the original registration.</p>
 *
 * <p>The oreproc2 slice appends the two remaining original entries once their outputs are
 * registered: {@code particle_higgs + ingotUranium -> ingot_schraranium} (original line 29)
 * and {@code particle_dark + ingotPlutonium -> ingot_euphemium} (original line 31). They are
 * appended after the two established entries so their indices stay stable.</p>
 *
 * <p>The original matches {@code OreDictStack}/{@code ComparableStack} with
 * {@code matchesRecipe(stack, true)}: the ingredient is a forge tag where the port has one
 * ({@code forge:ingots/u238}) and the direct item where it has not ({@code hbm:ingot_schrabidate}).</p>
 */
public final class ExposureChamberRecipes {
    /** One original {@code ExposureChamberRecipe}. */
    public record Recipe(ResourceLocation particle, @Nullable TagKey<Item> ingredientTag,
                         @Nullable ResourceLocation ingredientItem, ResourceLocation output, int count) {
        public boolean matchesParticle(ItemStack stack) {
            return !stack.isEmpty() && item(this.particle) == stack.getItem();
        }

        public boolean matchesIngredient(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (this.ingredientTag != null) return stack.is(this.ingredientTag);
            Item item = this.ingredientItem == null ? null : item(this.ingredientItem);
            return item != null && stack.is(item);
        }
    }

    private static final List<Recipe> RECIPES = List.of(
            new Recipe(id("particle_higgs"), forgeTag("ingots/u238"), null, id("ingot_schrabidium"), 1),
            new Recipe(id("particle_sparkticle"), null, id("ingot_schrabidate"), id("ingot_dineutronium"), 1),
            new Recipe(id("particle_higgs"), forgeTag("ingots/uranium"), null, id("ingot_schraranium"), 1),
            new Recipe(id("particle_dark"), forgeTag("ingots/plutonium"), null, id("ingot_euphemium"), 1)
    );

    /** The expensive-mode branch of the sparkticle recipe (original line 4, {@code if} arm). */
    public static final Recipe EXPENSIVE_RECIPE = new Recipe(id("particle_sparkticle"), null,
            id("item_expensive_degenerate_matter"), id("ingot_dineutronium"), 1);

    private ExposureChamberRecipes() { }

    /**
     * {@code ExposureChamberRecipes.getRecipe(particle, input)}, with the expensive-mode
     * branch: when expensive mode is on, a sparkticle only matches the degenerate-matter
     * recipe (the schrabidate recipe is not registered in that mode).
     */
    @Nullable public static Recipe getRecipe(ItemStack particle, ItemStack input) {
        if (particle.isEmpty() || input.isEmpty()) return null;
        if (HbmConfig.enableExpensiveMode() && EXPENSIVE_RECIPE.matchesParticle(particle)) {
            return EXPENSIVE_RECIPE.matchesIngredient(input) ? EXPENSIVE_RECIPE : null;
        }
        for (Recipe recipe : RECIPES) {
            if (recipe.matchesParticle(particle) && recipe.matchesIngredient(input)) return recipe;
        }
        return null;
    }

    /** The original {@code recipe.output}: a one-item stack, or EMPTY when the item is missing. */
    public static ItemStack output(Recipe recipe) {
        Item item = item(recipe.output());
        return item == null ? ItemStack.EMPTY : new ItemStack(item, recipe.count());
    }

    public static List<Recipe> recipes() { return RECIPES; }
    public static int recipeCount() { return RECIPES.size(); }

    @Nullable private static Item item(ResourceLocation id) { return ForgeRegistries.ITEMS.getValue(id); }

    private static ResourceLocation id(String path) { return new ResourceLocation("hbm", path); }

    private static TagKey<Item> forgeTag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
