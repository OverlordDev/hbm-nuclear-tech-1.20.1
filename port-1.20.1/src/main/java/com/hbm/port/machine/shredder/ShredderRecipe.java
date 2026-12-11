package com.hbm.port.machine.shredder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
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
 * One-input, up-to-eighteen-output shredder recipe. The original {@code ShredderRecipes} used a
 * {@code HashMap<ComparableStack, ItemStack>} with exactly one deterministic output; the port
 * keeps that deterministic behaviour but, as requested, lets a data recipe declare up to the
 * eighteen output slots of the machine. No chances are supported because the original had none.
 */
public class ShredderRecipe implements Recipe<Container> {
    public static final int MAX_OUTPUTS = 18;

    private final ResourceLocation id;
    private final Ingredient input;
    private final NonNullList<ItemStack> outputs;

    public ShredderRecipe(ResourceLocation id, Ingredient input, List<ItemStack> outputs) {
        if (outputs.isEmpty() || outputs.size() > MAX_OUTPUTS) {
            throw new IllegalArgumentException("Shredder recipes require one to eighteen outputs");
        }
        this.id = id;
        this.input = input;
        this.outputs = NonNullList.withSize(outputs.size(), ItemStack.EMPTY);
        for (int i = 0; i < outputs.size(); i++) this.outputs.set(i, outputs.get(i).copy());
    }

    public Ingredient input() { return input; }

    /** Copies of the declared outputs, in recipe order; never contains empty stacks. */
    public ItemStack[] copyOutputs() {
        ItemStack[] copy = new ItemStack[outputs.size()];
        for (int i = 0; i < outputs.size(); i++) copy[i] = outputs.get(i).copy();
        return copy;
    }

    public int outputCount() { return outputs.size(); }

    @Override public boolean matches(Container container, Level level) {
        return container.getContainerSize() >= 1 && input.test(container.getItem(0));
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return getResultItem(registry); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return outputs.get(0).copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, input); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ShredderRegistration.SHREDDER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ShredderRegistration.SHREDDER_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<ShredderRecipe> {
        @Override public ShredderRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonElement ingredient = json.get("ingredient");
            if (ingredient == null) throw new JsonSyntaxException("Shredder recipe is missing its ingredient");
            Ingredient input = Ingredient.fromJson(ingredient);

            JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
            if (array.size() < 1 || array.size() > MAX_OUTPUTS) throw new JsonSyntaxException("Shredder recipes require one to eighteen outputs");
            List<ItemStack> outputs = new ArrayList<>(array.size());
            for (int i = 0; i < array.size(); i++) {
                ItemStack stack = ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(array.get(i), "output"));
                if (stack.isEmpty()) throw new JsonSyntaxException("Shredder output " + i + " is empty");
                outputs.add(stack);
            }
            return new ShredderRecipe(id, input, outputs);
        }

        @Override public ShredderRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient input = Ingredient.fromNetwork(buffer);
            int count = buffer.readVarInt();
            if (count < 1 || count > MAX_OUTPUTS) throw new IllegalArgumentException("Invalid shredder output count " + count);
            List<ItemStack> outputs = new ArrayList<>(count);
            for (int i = 0; i < count; i++) outputs.add(buffer.readItem());
            return new ShredderRecipe(id, input, outputs);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ShredderRecipe recipe) {
            recipe.input.toNetwork(buffer);
            buffer.writeVarInt(recipe.outputs.size());
            for (ItemStack output : recipe.outputs) buffer.writeItem(output);
        }
    }
}
