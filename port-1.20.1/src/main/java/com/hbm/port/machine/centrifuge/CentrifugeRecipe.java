package com.hbm.port.machine.centrifuge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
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

/** One-input, up-to-four-output Centrifuge recipe from the original {@code CentrifugeRecipes}. */
public class CentrifugeRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient input;
    private final NonNullList<ItemStack> outputs;

    public CentrifugeRecipe(ResourceLocation id, Ingredient input, NonNullList<ItemStack> outputs) {
        this.id = id;
        this.input = input;
        this.outputs = NonNullList.withSize(4, ItemStack.EMPTY);
        for (int i = 0; i < outputs.size() && i < 4; i++) this.outputs.set(i, outputs.get(i).copy());
    }

    public Ingredient input() { return input; }

    /** The original CentrifugeRecipes.getOutput returns copies of every configured stack. */
    public ItemStack[] copyOutputs() {
        ItemStack[] copy = new ItemStack[4];
        for (int i = 0; i < 4; i++) copy[i] = outputs.get(i).copy();
        return copy;
    }

    @Override public boolean matches(Container container, Level level) {
        return container.getContainerSize() >= 1 && input.test(container.getItem(0));
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return getResultItem(registry); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return outputs.get(0).copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, input); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return CentrifugeRegistration.CENTRIFUGE_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return CentrifugeRegistration.CENTRIFUGE_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<CentrifugeRecipe> {
        @Override public CentrifugeRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonElement ingredient = json.get("ingredient");
            if (ingredient == null) throw new JsonSyntaxException("Centrifuge recipe is missing its ingredient");
            Ingredient input = Ingredient.fromJson(ingredient);

            JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
            if (array.size() < 1 || array.size() > 4) throw new JsonSyntaxException("Centrifuge recipes require one to four outputs");
            NonNullList<ItemStack> outputs = NonNullList.withSize(array.size(), ItemStack.EMPTY);
            for (int i = 0; i < array.size(); i++) {
                ItemStack stack = ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(array.get(i), "output"));
                if (stack.isEmpty()) throw new JsonSyntaxException("Centrifuge output " + i + " is empty");
                outputs.set(i, stack);
            }
            return new CentrifugeRecipe(id, input, outputs);
        }

        @Override public CentrifugeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient input = Ingredient.fromNetwork(buffer);
            int count = buffer.readVarInt();
            if (count < 1 || count > 4) throw new IllegalArgumentException("Invalid centrifuge output count " + count);
            NonNullList<ItemStack> outputs = NonNullList.withSize(count, ItemStack.EMPTY);
            for (int i = 0; i < count; i++) outputs.set(i, buffer.readItem());
            return new CentrifugeRecipe(id, input, outputs);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, CentrifugeRecipe recipe) {
            recipe.input.toNetwork(buffer);
            int count = 0;
            for (ItemStack output : recipe.outputs) if (!output.isEmpty()) count++;
            buffer.writeVarInt(count);
            for (ItemStack output : recipe.outputs) if (!output.isEmpty()) buffer.writeItem(output);
        }
    }
}
