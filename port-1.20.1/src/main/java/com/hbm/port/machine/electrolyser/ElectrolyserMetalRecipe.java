package com.hbm.port.machine.electrolyser;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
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
 * One {@code hbm:electrolyser_metal} entry, the data half of
 * {@code ElectrolyserMetalRecipes.ElectrolysisMetalRecipe}: a crystal or bedrock-ore input, two
 * molten material outputs and optional item by-products.
 *
 * <p>The original writes its molten outputs as {@code [materialName, amount]} and consumes 100 mB
 * of nitric acid per operation. The port has no {@code Mats}/{@code MaterialShapes} and no
 * crucible casting, and none of the original crystal or bedrock-ore items exist, so no entry can
 * be ported in this slice. The type and its serializer are registered so the original data shape
 * has a home once the material system arrives; see {@code merge/electrolyser/NOTES.md} for the
 * full list of skipped inputs.</p>
 */
public class ElectrolyserMetalRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient input;
    @Nullable private final MaterialOutput output1;
    @Nullable private final MaterialOutput output2;
    private final List<ItemStack> byproducts;
    private final int duration;

    public ElectrolyserMetalRecipe(ResourceLocation id, Ingredient input, @Nullable MaterialOutput output1,
            @Nullable MaterialOutput output2, List<ItemStack> byproducts, int duration) {
        if (input == null) throw new IllegalArgumentException("Electrolyser metal input must not be null");
        if (output1 == null && output2 == null) throw new IllegalArgumentException("Electrolyser metal recipe needs an output");
        if (duration <= 0) throw new IllegalArgumentException("Electrolyser metal duration must be positive");
        this.id = id;
        this.input = input;
        this.output1 = output1;
        this.output2 = output2;
        this.byproducts = List.copyOf(byproducts);
        this.duration = duration;
    }

    public Ingredient input() { return this.input; }
    @Nullable public MaterialOutput output1() { return this.output1; }
    @Nullable public MaterialOutput output2() { return this.output2; }
    public List<ItemStack> byproducts() { return this.byproducts; }
    public int duration() { return this.duration; }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return ElectrolyserRegistration.ELECTROLYSER_METAL_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<ElectrolyserMetalRecipe> {
        @Override public ElectrolyserMetalRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
            MaterialOutput output1 = json.has("output1") ? readOutput(json.getAsJsonArray("output1")) : null;
            MaterialOutput output2 = json.has("output2") ? readOutput(json.getAsJsonArray("output2")) : null;

            List<ItemStack> byproducts = new ArrayList<>();
            if (json.has("byproducts")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "byproducts");
                for (int i = 0; i < array.size(); i++) {
                    byproducts.add(ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(array.get(i), "byproducts[" + i + "]")));
                }
            }
            int duration = json.has("duration") ? GsonHelper.getAsInt(json, "duration") : 600;
            return new ElectrolyserMetalRecipe(id, input, output1, output2, byproducts, duration);
        }

        @Override public ElectrolyserMetalRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient input = Ingredient.fromNetwork(buffer);
            MaterialOutput output1 = buffer.readBoolean() ? new MaterialOutput(buffer.readUtf(), buffer.readVarInt()) : null;
            MaterialOutput output2 = buffer.readBoolean() ? new MaterialOutput(buffer.readUtf(), buffer.readVarInt()) : null;
            int count = buffer.readVarInt();
            List<ItemStack> byproducts = new ArrayList<>(count);
            for (int i = 0; i < count; i++) byproducts.add(buffer.readItem());
            return new ElectrolyserMetalRecipe(id, input, output1, output2, byproducts, buffer.readVarInt());
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ElectrolyserMetalRecipe recipe) {
            recipe.input.toNetwork(buffer);
            writeOutput(buffer, recipe.output1);
            writeOutput(buffer, recipe.output2);
            buffer.writeVarInt(recipe.byproducts.size());
            for (ItemStack stack : recipe.byproducts) buffer.writeItem(stack);
            buffer.writeVarInt(recipe.duration);
        }

        private static void writeOutput(FriendlyByteBuf buffer, @Nullable MaterialOutput output) {
            buffer.writeBoolean(output != null);
            if (output != null) {
                buffer.writeUtf(output.material());
                buffer.writeVarInt(output.amount());
            }
        }

        private static MaterialOutput readOutput(JsonArray array) {
            if (array.size() != 2) throw new JsonSyntaxException("Electrolyser metal output must be [material, amount]");
            String material = GsonHelper.convertToString(array.get(0), "material");
            int amount = GsonHelper.convertToInt(array.get(1), "amount");
            if (amount <= 0) throw new JsonSyntaxException("Electrolyser metal output amount must be positive");
            return new MaterialOutput(material, amount);
        }
    }

    /** One molten output: the original material name and its amount in material units. */
    public record MaterialOutput(String material, int amount) {
        public MaterialOutput {
            if (material == null || material.isEmpty()) throw new IllegalArgumentException("Material name must not be empty");
            if (amount <= 0) throw new IllegalArgumentException("Material amount must be positive");
        }
    }

    /** {@code ElectrolyserMetalRecipes.getRecipe}; empty until a metal entry and the material system exist. */
    @Nullable public static ElectrolyserMetalRecipe find(Level level, ItemStack stack) {
        if (level == null || stack == null || stack.isEmpty()) return null;
        for (ElectrolyserMetalRecipe recipe : level.getRecipeManager().getAllRecipesFor(ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get())) {
            if (recipe.input.test(stack)) return recipe;
        }
        return null;
    }

    @Override public String toString() {
        return "ElectrolyserMetalRecipe[" + this.id + "]";
    }
}
