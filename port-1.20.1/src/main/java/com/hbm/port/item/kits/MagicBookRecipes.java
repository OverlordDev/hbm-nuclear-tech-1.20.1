package com.hbm.port.item.kits;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of the three original {@code MagicRecipes} that can be expressed with ported items:
 * {@code rod_of_discord}, {@code mysteryshovel}, {@code ingot_electronium} and (as an ordered
 * 3-input recipe) the missing items are simply rejected. Matching follows the original slot
 * order rule: non-empty slots are collected in slot order 0..3 and compared one-by-one against
 * the recipe input list. Recipes whose inputs or outputs are absent from the port
 * ({@code ingot_u238m2} three metadatas, {@code balefire_and_steel}, {@code diamond_gavel},
 * {@code mese_gavel}) are documented in {@code merge/kits1/NOTES.md}.
 */
public final class MagicBookRecipes {
    public record Recipe(List<String> inputs, String output) { }

    private static final List<Recipe> RECIPES = List.of(
            new Recipe(List.of("minecraft:ender_pearl", "minecraft:blaze_rod", "hbm:nugget_euphemium"),
                    "hbm:rod_of_discord"),
            new Recipe(List.of("minecraft:iron_shovel", "minecraft:bone", "hbm:ingot_starmetal", "hbm:ducttape"),
                    "hbm:mysteryshovel"),
            new Recipe(List.of("hbm:pellet_charged", "hbm:pellet_charged", "hbm:ingot_dineutronium",
                    "hbm:ingot_dineutronium"), "hbm:ingot_electronium"));

    private MagicBookRecipes() { }

    /** Original {@code MagicRecipes.getRecipe(InventoryCrafting)}. */
    public static ItemStack match(ItemStack[] slots) {
        List<String> present = new ArrayList<>();
        for (ItemStack stack : slots) {
            if (stack == null || stack.isEmpty()) continue;
            present.add(key(stack));
        }
        for (Recipe recipe : RECIPES) {
            if (!recipe.inputs().equals(present)) continue;
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(recipe.output()));
            if (item != Items.AIR) return new ItemStack(item);
        }
        return ItemStack.EMPTY;
    }

    private static String key(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id == null ? "" : id.toString();
    }

    public static List<Recipe> all() {
        return RECIPES;
    }
}
