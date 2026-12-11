package com.hbm.port.machine.press;

import com.hbm.port.item.ItemStamp;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of PressRecipes.getOutput. Only the PLATE recipes whose ingots and plates exist in the port are
 * registered: copper, steel, lead, aluminium and titanium. All FLAT recipes need dusts, biomass or
 * briquettes that are not ported yet, so no FLAT recipe exists and flat stamps produce nothing.
 */
public final class PressRecipes {
    private record PlateRecipe(TagKey<Item> input, ResourceLocation output) { }

    private static final List<PlateRecipe> PLATE_RECIPES = List.of(
            new PlateRecipe(tag("copper"), id("plate_copper")),
            new PlateRecipe(tag("steel"), id("plate_steel")),
            new PlateRecipe(tag("lead"), id("plate_lead")),
            new PlateRecipe(tag("aluminum"), id("plate_aluminium")),
            new PlateRecipe(tag("titanium"), id("plate_titanium")));

    private PressRecipes() { }

    private static TagKey<Item> tag(String metal) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/" + metal));
    }

    private static ResourceLocation id(String path) { return new ResourceLocation("hbm", path); }

    /** Mirrors the original key lookup: stamp type first, then the input stack. Returns EMPTY for no match. */
    public static ItemStack getOutput(ItemStack ingredient, ItemStack stamp) {
        if (ingredient.isEmpty() || stamp.isEmpty() || !(stamp.getItem() instanceof ItemStamp itemStamp)) return ItemStack.EMPTY;
        if (itemStamp.stampType() != ItemStamp.StampType.PLATE) return ItemStack.EMPTY;
        for (PlateRecipe recipe : PLATE_RECIPES) {
            if (!ingredient.is(recipe.input())) continue;
            Item output = ForgeRegistries.ITEMS.getValue(recipe.output());
            return output == null ? ItemStack.EMPTY : new ItemStack(output);
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasRecipe(ItemStack ingredient, ItemStack stamp) {
        return !getOutput(ingredient, stamp).isEmpty();
    }
}
