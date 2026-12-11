package com.hbm.port.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.HbmPort;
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

public class BlastFurnaceRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient first, second;
    private final int firstCount, secondCount, duration;
    private final ItemStack result, byproduct;

    public BlastFurnaceRecipe(ResourceLocation id, Ingredient first, int firstCount, Ingredient second, int secondCount,
                              ItemStack result, ItemStack byproduct, int duration) {
        this.id = id; this.first = first; this.firstCount = firstCount; this.second = second; this.secondCount = secondCount;
        this.result = result.copy(); this.byproduct = byproduct.copy(); this.duration = duration;
    }
    private boolean matchesPair(ItemStack a, ItemStack b) {
        return first.test(a) && a.getCount() >= firstCount && second.test(b) && b.getCount() >= secondCount;
    }
    @Override public boolean matches(Container container, Level level) {
        return container.getContainerSize() >= 2 && (matchesPair(container.getItem(0), container.getItem(1)) || matchesPair(container.getItem(1), container.getItem(0)));
    }
    public int firstInputCount() { return firstCount; }
    public int secondInputCount() { return secondCount; }
    public int duration() { return duration; }
    public ItemStack byproduct() { return byproduct.copy(); }
    public boolean firstIngredientMatches(ItemStack stack) { return first.test(stack) && stack.getCount() >= firstCount; }
    public boolean secondIngredientMatches(ItemStack stack) { return second.test(stack) && stack.getCount() >= secondCount; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return result.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, first, second); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return HbmPort.BLAST_RECIPE_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return HbmPort.BLAST_RECIPE_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<BlastFurnaceRecipe> {
        @Override public BlastFurnaceRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray inputs = GsonHelper.getAsJsonArray(json, "ingredients");
            if (inputs.size() != 2) throw new JsonSyntaxException("Blast furnace recipes require exactly two ingredients");
            JsonObject a = GsonHelper.convertToJsonObject(inputs.get(0), "first ingredient");
            JsonObject b = GsonHelper.convertToJsonObject(inputs.get(1), "second ingredient");
            int aCount = GsonHelper.getAsInt(a, "count", 1), bCount = GsonHelper.getAsInt(b, "count", 1);
            int duration = GsonHelper.getAsInt(json, "duration");
            if (aCount <= 0 || bCount <= 0 || duration <= 0) throw new JsonSyntaxException("Ingredient counts and duration must be positive");
            Ingredient aIngredient = Ingredient.fromJson(GsonHelper.getAsJsonObject(a, "ingredient"));
            Ingredient bIngredient = Ingredient.fromJson(GsonHelper.getAsJsonObject(b, "ingredient"));
            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            ItemStack byproduct = json.has("byproduct") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "byproduct")) : ItemStack.EMPTY;
            return new BlastFurnaceRecipe(id, aIngredient, aCount, bIngredient, bCount, output, byproduct, duration);
        }
        @Override public BlastFurnaceRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient a = Ingredient.fromNetwork(buffer); int aCount = buffer.readVarInt();
            Ingredient b = Ingredient.fromNetwork(buffer); int bCount = buffer.readVarInt();
            return new BlastFurnaceRecipe(id, a, aCount, b, bCount, buffer.readItem(), buffer.readItem(), buffer.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, BlastFurnaceRecipe recipe) {
            recipe.first.toNetwork(buffer); buffer.writeVarInt(recipe.firstCount);
            recipe.second.toNetwork(buffer); buffer.writeVarInt(recipe.secondCount);
            buffer.writeItem(recipe.result); buffer.writeItem(recipe.byproduct); buffer.writeVarInt(recipe.duration);
        }
    }
}
