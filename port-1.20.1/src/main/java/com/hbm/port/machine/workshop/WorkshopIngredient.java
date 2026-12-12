package com.hbm.port.machine.workshop;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** One item ingredient of a workshop recipe: a Forge ingredient plus the original stack size. */
public record WorkshopIngredient(Ingredient ingredient, int count) {
    public WorkshopIngredient {
        if (ingredient == null) throw new IllegalArgumentException("Workshop ingredient must not be null");
        if (count <= 0) throw new IllegalArgumentException("Workshop ingredient count must be positive");
    }

    /** {@code AStack.matchesRecipe(stack, true)} plus the original stack size check. */
    public boolean test(ItemStack stack) {
        return !stack.isEmpty() && stack.getCount() >= this.count && this.ingredient.test(stack);
    }

    /** Reads a plain {@code {"item": ...}} or tag {@code {"tag": ...}} ingredient. */
    public static Ingredient readIngredient(JsonObject json) {
        if (json.has("tag")) {
            ResourceLocation tag = new ResourceLocation(GsonHelper.getAsString(json, "tag"));
            return Ingredient.of(TagKey.create(Registries.ITEM, tag));
        }
        Item item = GsonHelper.getAsItem(json, "item");
        return Ingredient.of(new ItemStack(item));
    }

    /** Reads {@code {"fluid": "PEROXIDE"}}; unknown and unported fluids are rejected. */
    public static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported workshop fluid " + name);
        return fluid;
    }
}
