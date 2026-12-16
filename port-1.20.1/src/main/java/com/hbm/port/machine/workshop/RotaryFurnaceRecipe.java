package com.hbm.port.machine.workshop;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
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
import net.minecraft.world.level.Level;

/**
 * One {@code hbm:rotary_furnace} entry, the port of
 * {@code RotaryFurnaceRecipes.RotaryFurnaceRecipe}.
 *
 * <p>Values are the original ones: up to three item ingredients with counts, an optional fluid
 * input, a molten {@code [material, amount]} output, a {@code duration} in ticks and a
 * {@code steam} cost per tick. The output keeps the original material name and unit amount
 * (72 units per ingot). A recipe may have no item ingredients when it has a fluid input, as in
 * the original fluid-only {@code aluminium_from_sodium_aluminate} row.</p>
 */
public class RotaryFurnaceRecipe implements Recipe<Container> {
    public static final int INPUT_SLOTS = 3;

    private final ResourceLocation id;
    private final List<WorkshopIngredient> ingredients;
    @Nullable private final HbmFluid fluid;
    private final int fluidAmount;
    private final RotaryMaterial output;
    private final int outputAmount;
    private final int duration;
    private final int steam;

    public RotaryFurnaceRecipe(ResourceLocation id, List<WorkshopIngredient> ingredients, @Nullable HbmFluid fluid,
            int fluidAmount, RotaryMaterial output, int outputAmount, int duration, int steam) {
        if (ingredients.isEmpty() && fluid == null) throw new IllegalArgumentException("Rotary furnace recipe needs at least one input");
        if (output == null) throw new IllegalArgumentException("Rotary furnace recipe needs an output material");
        if (outputAmount <= 0) throw new IllegalArgumentException("Rotary furnace output must be positive");
        if (outputAmount > RotaryMaterial.MAX_OUTPUT) throw new IllegalArgumentException("Rotary furnace output exceeds maxOutput");
        if (duration <= 0) throw new IllegalArgumentException("Rotary furnace duration must be positive");
        if (steam < 0) throw new IllegalArgumentException("Rotary furnace steam must not be negative");
        if (fluid != null && fluid.isNone()) throw new IllegalArgumentException("Rotary furnace fluid must be ported");
        if (fluid == null && fluidAmount != 0) throw new IllegalArgumentException("Rotary furnace fluid amount without a fluid");
        if (fluid != null && fluidAmount <= 0) throw new IllegalArgumentException("Rotary furnace fluid amount must be positive");
        this.id = id;
        this.ingredients = List.copyOf(ingredients);
        this.fluid = fluid;
        this.fluidAmount = fluidAmount;
        this.output = output;
        this.outputAmount = outputAmount;
        this.duration = duration;
        this.steam = steam;
    }

    public List<WorkshopIngredient> ingredients() { return this.ingredients; }
    @Nullable public HbmFluid fluid() { return this.fluid; }
    public int fluidAmount() { return this.fluidAmount; }
    public RotaryMaterial output() { return this.output; }
    public int outputAmount() { return this.outputAmount; }
    public int duration() { return this.duration; }
    public int steam() { return this.steam; }

    /**
     * {@code RotaryFurnaceRecipes.getRecipe} item pass: every non-empty input must match one
     * still-unused ingredient with enough count, and every ingredient must be used. The fluid
     * type is checked by {@link RotaryFurnaceRecipes#find}.
     */
    public boolean matches(List<ItemStack> inputs) {
        List<WorkshopIngredient> remaining = new ArrayList<>(this.ingredients);
        for (ItemStack input : inputs) {
            if (input == null || input.isEmpty()) continue;
            boolean matched = false;
            var iterator = remaining.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().test(input)) {
                    iterator.remove();
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }
        return remaining.isEmpty();
    }

    @Override public boolean matches(Container container, Level level) {
        List<ItemStack> inputs = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++) inputs.add(container.getItem(i));
        return this.matches(inputs);
    }

    /** {@code consumeItems}: each ingredient is taken from the first of slots 0..2 that holds enough. */
    public void consume(Container container) {
        for (WorkshopIngredient ingredient : this.ingredients) {
            for (int i = 0; i < INPUT_SLOTS; i++) {
                if (ingredient.test(container.getItem(i))) {
                    container.removeItem(i, ingredient.count());
                    break;
                }
            }
        }
    }

    @Override public boolean isSpecial() { return true; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (WorkshopIngredient ingredient : this.ingredients) list.add(ingredient.ingredient());
        return list;
    }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return WorkshopRegistration.ROTARY_FURNACE_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return WorkshopRegistration.ROTARY_FURNACE_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<RotaryFurnaceRecipe> {
        @Override public RotaryFurnaceRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray inputArray = GsonHelper.getAsJsonArray(json, "inputs");
            List<WorkshopIngredient> ingredients = new ArrayList<>(inputArray.size());
            for (int i = 0; i < inputArray.size(); i++) {
                JsonObject inputJson = GsonHelper.convertToJsonObject(inputArray.get(i), "inputs[" + i + "]");
                JsonObject ingredientJson = GsonHelper.getAsJsonObject(inputJson, "ingredient");
                int count = GsonHelper.getAsInt(inputJson, "count", 1);
                ingredients.add(new WorkshopIngredient(WorkshopIngredient.readIngredient(ingredientJson), count));
            }

            HbmFluid fluid = null;
            int fluidAmount = 0;
            if (json.has("fluid")) {
                JsonObject fluidJson = GsonHelper.getAsJsonObject(json, "fluid");
                fluid = WorkshopIngredient.readFluid(fluidJson);
                fluidAmount = GsonHelper.getAsInt(fluidJson, "amount");
            }
            if (ingredients.isEmpty() && fluid == null) {
                throw new JsonSyntaxException("Rotary furnace recipe needs at least one item or fluid input");
            }

            JsonArray outputArray = GsonHelper.getAsJsonArray(json, "output");
            if (outputArray.size() != 2) throw new JsonSyntaxException("Rotary furnace output must be [material, amount]");
            String materialName = GsonHelper.convertToString(outputArray.get(0), "material");
            RotaryMaterial output = RotaryMaterial.byName(materialName);
            if (output == null) throw new JsonSyntaxException("Unknown rotary furnace material " + materialName);
            int outputAmount = GsonHelper.convertToInt(outputArray.get(1), "amount");

            int duration = GsonHelper.getAsInt(json, "duration");
            int steam = GsonHelper.getAsInt(json, "steam");
            return new RotaryFurnaceRecipe(id, ingredients, fluid, fluidAmount, output, outputAmount, duration, steam);
        }

        @Override public RotaryFurnaceRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            List<WorkshopIngredient> ingredients = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                int count = buffer.readVarInt();
                ItemStack[] stacks = new ItemStack[buffer.readVarInt()];
                for (int j = 0; j < stacks.length; j++) stacks[j] = buffer.readItem();
                ingredients.add(new WorkshopIngredient(Ingredient.of(stacks), count));
            }
            HbmFluid fluid = buffer.readBoolean() ? HbmFluids.fromName(buffer.readUtf()) : null;
            int fluidAmount = fluid == null ? 0 : buffer.readVarInt();
            RotaryMaterial output = RotaryMaterial.byId(buffer.readVarInt());
            int outputAmount = buffer.readVarInt();
            int duration = buffer.readVarInt();
            int steam = buffer.readVarInt();
            return new RotaryFurnaceRecipe(id, ingredients, fluid, fluidAmount, output, outputAmount, duration, steam);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, RotaryFurnaceRecipe recipe) {
            buffer.writeVarInt(recipe.ingredients.size());
            for (WorkshopIngredient ingredient : recipe.ingredients) {
                buffer.writeVarInt(ingredient.count());
                ItemStack[] stacks = ingredient.ingredient().getItems();
                buffer.writeVarInt(stacks.length);
                for (ItemStack stack : stacks) buffer.writeItem(stack);
            }
            buffer.writeBoolean(recipe.fluid != null);
            if (recipe.fluid != null) {
                buffer.writeUtf(recipe.fluid.getName());
                buffer.writeVarInt(recipe.fluidAmount);
            }
            buffer.writeVarInt(recipe.output.id());
            buffer.writeVarInt(recipe.outputAmount);
            buffer.writeVarInt(recipe.duration);
            buffer.writeVarInt(recipe.steam);
        }
    }

    @Override public String toString() {
        return "RotaryFurnaceRecipe[" + this.id + ", " + this.output.materialName() + " x" + this.outputAmount + "]";
    }
}
