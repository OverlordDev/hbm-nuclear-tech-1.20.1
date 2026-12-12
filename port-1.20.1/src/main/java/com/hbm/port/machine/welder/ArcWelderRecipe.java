package com.hbm.port.machine.welder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * One {@code hbm:arc_welder} entry, the port of
 * {@code ArcWelderRecipes.ArcWelderRecipe}.
 *
 * <p>The original recipe was a pair of two- or three-item ingredients plus an optional fluid
 * input, an output with a count, a {@code duration} in ticks and a {@code consumption} in HE per
 * tick. Those fields are kept verbatim. {@code matches} reproduces
 * {@code ArcWelderRecipes.getRecipe}: every non-empty input stack must match one still-unused
 * ingredient and carry at least the ingredient's count, every ingredient must be used, and extra
 * inputs are rejected. {@code consume} reproduces {@code consumeItems}: each ingredient is taken
 * from the first of slots 0..2 that holds enough of it.</p>
 */
public class ArcWelderRecipe implements Recipe<Container> {
    /** The three item input slots of {@code TileEntityMachineArcWelder}. */
    public static final int INPUT_SLOTS = 3;

    private final ResourceLocation id;
    private final List<IngredientStack> ingredients;
    @Nullable private final HbmFluid fluid;
    private final int fluidAmount;
    private final ItemStack output;
    private final int duration;
    private final long consumption;

    public ArcWelderRecipe(ResourceLocation id, List<IngredientStack> ingredients, @Nullable HbmFluid fluid,
            int fluidAmount, ItemStack output, int duration, long consumption) {
        if (ingredients.isEmpty()) throw new IllegalArgumentException("Arc welder recipe needs at least one input");
        if (output.isEmpty()) throw new IllegalArgumentException("Arc welder recipe needs an output");
        if (duration <= 0) throw new IllegalArgumentException("Arc welder duration must be positive");
        if (consumption < 0) throw new IllegalArgumentException("Arc welder consumption must not be negative");
        if (fluid != null && fluid.isNone()) throw new IllegalArgumentException("Arc welder fluid must be ported");
        if (fluid == null && fluidAmount != 0) throw new IllegalArgumentException("Arc welder fluid amount without a fluid");
        if (fluid != null && fluidAmount <= 0) throw new IllegalArgumentException("Arc welder fluid amount must be positive");
        this.id = id;
        this.ingredients = List.copyOf(ingredients);
        this.fluid = fluid;
        this.fluidAmount = fluidAmount;
        this.output = output.copy();
        this.duration = duration;
        this.consumption = consumption;
    }

    public List<IngredientStack> ingredients() { return this.ingredients; }
    @Nullable public HbmFluid fluid() { return this.fluid; }
    public int fluidAmount() { return this.fluidAmount; }
    public ItemStack output() { return this.output.copy(); }
    public int duration() { return this.duration; }
    public long consumption() { return this.consumption; }

    /** The original matcher, applied to the three machine input slots (extra slots are ignored). */
    @Override public boolean matches(Container container, Level level) {
        List<ItemStack> inputs = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) inputs.add(stack);
        }
        return this.matches(inputs);
    }

    /** {@code ArcWelderRecipes.getRecipe} input pass, without the {@link Container} wrapper. */
    public boolean matches(List<ItemStack> inputs) {
        List<IngredientStack> remaining = new ArrayList<>(this.ingredients);
        for (ItemStack stack : inputs) {
            boolean matched = false;
            Iterator<IngredientStack> iterator = remaining.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().test(stack)) {
                    iterator.remove();
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }
        return remaining.isEmpty();
    }

    /** {@code consumeItems}: each ingredient is taken from the first slot that can supply it. */
    public void consume(Container container) {
        for (IngredientStack ingredient : this.ingredients) {
            for (int i = 0; i < INPUT_SLOTS; i++) {
                ItemStack stack = container.getItem(i);
                if (ingredient.test(stack)) {
                    container.removeItem(i, ingredient.count());
                    break;
                }
            }
        }
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.output.copy(); }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return WelderRegistration.ARC_WELDER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return WelderRegistration.ARC_WELDER_TYPE.get(); }

    /** The three item ingredients, for recipe viewers; the fluid input is not representable here. */
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (IngredientStack ingredient : this.ingredients) list.add(ingredient.ingredient());
        return list;
    }

    /** One item ingredient: a Forge ingredient plus the original per-operation count. */
    public record IngredientStack(Ingredient ingredient, int count) {
        public IngredientStack {
            if (ingredient == null) throw new IllegalArgumentException("Arc welder ingredient must not be null");
            if (count <= 0) throw new IllegalArgumentException("Arc welder ingredient count must be positive");
        }

        /** {@code AStack.matchesRecipe(stack, true)} plus the original stack size check. */
        public boolean test(ItemStack stack) {
            return !stack.isEmpty() && stack.getCount() >= this.count && this.ingredient.test(stack);
        }
    }

    public static class Serializer implements RecipeSerializer<ArcWelderRecipe> {
        @Override public ArcWelderRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray inputArray = GsonHelper.getAsJsonArray(json, "inputs");
            if (inputArray.isEmpty()) throw new JsonSyntaxException("Arc welder recipe needs at least one input");
            List<IngredientStack> ingredients = new ArrayList<>(inputArray.size());
            for (int i = 0; i < inputArray.size(); i++) {
                JsonObject inputJson = GsonHelper.convertToJsonObject(inputArray.get(i), "inputs[" + i + "]");
                JsonObject ingredientJson = GsonHelper.getAsJsonObject(inputJson, "ingredient");
                Ingredient ingredient = readIngredient(ingredientJson);
                int count = GsonHelper.getAsInt(inputJson, "count", 1);
                ingredients.add(new IngredientStack(ingredient, count));
            }

            HbmFluid fluid = null;
            int fluidAmount = 0;
            if (json.has("fluid")) {
                JsonObject fluidJson = GsonHelper.getAsJsonObject(json, "fluid");
                fluid = readFluid(fluidJson);
                fluidAmount = GsonHelper.getAsInt(fluidJson, "amount");
            }

            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            int duration = GsonHelper.getAsInt(json, "duration");
            long consumption = GsonHelper.getAsLong(json, "consumption");
            return new ArcWelderRecipe(id, ingredients, fluid, fluidAmount, output, duration, consumption);
        }

        @Override public ArcWelderRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            int ingredientCount = buffer.readVarInt();
            List<IngredientStack> ingredients = new ArrayList<>(ingredientCount);
            for (int i = 0; i < ingredientCount; i++) {
                int count = buffer.readVarInt();
                ItemStack[] stacks = new ItemStack[buffer.readVarInt()];
                for (int j = 0; j < stacks.length; j++) stacks[j] = buffer.readItem();
                ingredients.add(new IngredientStack(Ingredient.of(stacks), count));
            }
            HbmFluid fluid = buffer.readBoolean() ? HbmFluids.fromName(buffer.readUtf()) : null;
            int fluidAmount = fluid == null ? 0 : buffer.readVarInt();
            ItemStack output = buffer.readItem();
            int duration = buffer.readVarInt();
            long consumption = buffer.readLong();
            return new ArcWelderRecipe(id, ingredients, fluid, fluidAmount, output, duration, consumption);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ArcWelderRecipe recipe) {
            buffer.writeVarInt(recipe.ingredients.size());
            for (IngredientStack ingredient : recipe.ingredients) {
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
            buffer.writeItem(recipe.output);
            buffer.writeVarInt(recipe.duration);
            buffer.writeLong(recipe.consumption);
        }
    }

    /** Reads a plain {@code {"item": ...}} or tag {@code {"tag": ...}} ingredient. */
    static Ingredient readIngredient(JsonObject json) {
        if (json.has("tag")) {
            ResourceLocation tag = new ResourceLocation(GsonHelper.getAsString(json, "tag"));
            return Ingredient.of(TagKey.create(Registries.ITEM, tag));
        }
        Item item = GsonHelper.getAsItem(json, "item");
        return Ingredient.of(new ItemStack(item));
    }

    /** Reads {@code {"fluid": "OXYGEN"}}; unknown and unported fluids are rejected. */
    static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported arc welder fluid " + name);
        return fluid;
    }

    @Override public String toString() {
        return "ArcWelderRecipe[" + this.id + ", " + this.output + "]";
    }
}
