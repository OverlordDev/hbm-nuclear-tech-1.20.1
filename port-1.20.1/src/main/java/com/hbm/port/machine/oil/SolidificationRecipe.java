package com.hbm.port.machine.oil;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Locale;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * One solidification entry: a fluid amount in, one item out. Port of the
 * {@code HashMap<FluidType, Pair<Integer, ItemStack>>} of {@code SolidificationRecipes}.
 *
 * <p>The original matched the machine's current tank type and produced a fixed stack; there is no
 * chance-based output and none here. Matching is by fluid, so {@link #matches} is never used by the
 * machine; {@link SolidificationRecipes#find} scans the loaded recipes instead.</p>
 */
public class SolidificationRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final HbmFluid input;
    private final int amount;
    private final ItemStack output;

    public SolidificationRecipe(ResourceLocation id, HbmFluid input, int amount, ItemStack output) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Solidification recipe input fluid is not ported");
        if (amount < 1) throw new IllegalArgumentException("Solidification recipe amount must be positive");
        if (output.isEmpty()) throw new IllegalArgumentException("Solidification recipe output is empty");
        this.id = id;
        this.input = input;
        this.amount = amount;
        this.output = output.copy();
    }

    public HbmFluid input() { return this.input; }
    public int amount() { return this.amount; }
    public ItemStack output() { return this.output.copy(); }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.output.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return LiquefactorRegistration.SOLIDIFIER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return LiquefactorRegistration.SOLIDIFIER_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<SolidificationRecipe> {
        @Override public SolidificationRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject input = GsonHelper.getAsJsonObject(json, "input");
            HbmFluid fluid = readFluid(input);
            int amount = GsonHelper.getAsInt(input, "amount");
            if (amount < 1) throw new JsonSyntaxException("Solidification recipe amount must be positive");
            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            if (output.isEmpty()) throw new JsonSyntaxException("Solidification recipe output is empty");
            return new SolidificationRecipe(id, fluid, amount, output);
        }

        @Override public SolidificationRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            HbmFluid fluid = HbmFluids.fromName(buffer.readUtf());
            return new SolidificationRecipe(id, fluid, buffer.readVarInt(), buffer.readItem());
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, SolidificationRecipe recipe) {
            buffer.writeUtf(recipe.input.getName());
            buffer.writeVarInt(recipe.amount);
            buffer.writeItem(recipe.output);
        }
    }

    /** Resolves {@code {"fluid": "WATER", "amount": 1000}}; unknown fluids are rejected. */
    static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
        return fluid;
    }

    @Override public String toString() {
        return "SolidificationRecipe[" + this.id + ", " + this.input + " x" + this.amount + "]";
    }
}
