package com.hbm.port.machine.pyrocoker;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import javax.annotation.Nullable;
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
 * One coker entry, port of the {@code Triplet<Integer, ItemStack, FluidStack>} values of
 * {@code CokerRecipes}: a fluid, the amount consumed per operation, the coke item produced and an
 * optional fluid byproduct.
 *
 * <p>The coker does not use a per-recipe duration; {@code TileEntityMachineCoker.processTime} is
 * the global 20,000 TU operation. The lookups are therefore keyed by fluid only, exactly like
 * {@code CokerRecipes.getOutput(FluidType)}.</p>
 */
public class CokerRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final HbmFluid input;
    private final int inputAmount;
    private final ItemStack output;
    @Nullable private final PyroOvenRecipe.FluidAmount byproduct;

    public CokerRecipe(ResourceLocation id, HbmFluid input, int inputAmount, ItemStack output,
            @Nullable PyroOvenRecipe.FluidAmount byproduct) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Coker recipe input is not ported");
        if (inputAmount <= 0) throw new IllegalArgumentException("Coker recipe input amount must be positive");
        if (byproduct != null && byproduct.amount() < 0) throw new IllegalArgumentException("Coker byproduct must not be negative");
        this.id = id;
        this.input = input;
        this.inputAmount = inputAmount;
        this.output = output == null ? ItemStack.EMPTY : output.copy();
        this.byproduct = byproduct;
    }

    public HbmFluid input() { return this.input; }
    public int inputAmount() { return this.inputAmount; }
    public boolean hasOutput() { return !this.output.isEmpty(); }
    public ItemStack output() { return this.output.copy(); }
    public boolean hasByproduct() { return this.byproduct != null; }
    public PyroOvenRecipe.FluidAmount byproduct() { return this.byproduct; }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.output.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return PyroCokerRegistration.COKER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return PyroCokerRegistration.COKER_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<CokerRecipe> {
        @Override public CokerRecipe fromJson(ResourceLocation id, JsonObject json) {
            PyroOvenRecipe.FluidAmount input = PyroOvenRecipe.readFluid(readObject(json, "input"));
            ItemStack output = json.has("output")
                    ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output")) : ItemStack.EMPTY;
            PyroOvenRecipe.FluidAmount byproduct = json.has("byproduct")
                    ? PyroOvenRecipe.readFluid(GsonHelper.getAsJsonObject(json, "byproduct")) : null;
            return new CokerRecipe(id, input.fluid(), input.amount(), output, byproduct);
        }

        @Override public CokerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            PyroOvenRecipe.FluidAmount input = PyroOvenRecipe.readFluid(buffer);
            ItemStack output = buffer.readItem();
            PyroOvenRecipe.FluidAmount byproduct = buffer.readBoolean() ? PyroOvenRecipe.readFluid(buffer) : null;
            return new CokerRecipe(id, input.fluid(), input.amount(), output, byproduct);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, CokerRecipe recipe) {
            PyroOvenRecipe.writeFluid(buffer, new PyroOvenRecipe.FluidAmount(recipe.input, recipe.inputAmount));
            buffer.writeItem(recipe.output);
            buffer.writeBoolean(recipe.byproduct != null);
            if (recipe.byproduct != null) PyroOvenRecipe.writeFluid(buffer, recipe.byproduct);
        }

        /** The coker JSON nests the amount inside {@code input}, like the original {@code FluidStack}. */
        private static JsonObject readObject(JsonObject json, String key) {
            if (!json.has(key)) throw new JsonSyntaxException("Coker recipe is missing " + key);
            return GsonHelper.convertToJsonObject(json.get(key), key);
        }
    }

    @Override public String toString() {
        return "CokerRecipe[" + this.id + ", " + this.input + " x" + this.inputAmount + "]";
    }
}
