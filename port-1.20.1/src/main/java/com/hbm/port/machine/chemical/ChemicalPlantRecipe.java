package com.hbm.port.machine.chemical;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * Port of one {@code GenericRecipe} of {@code ChemicalPlantRecipes}: up to three positional item
 * inputs with counts, up to three fluid inputs with pressure, up to three item outputs with the
 * original per-item chance, up to three fluid outputs, a duration in ticks and a per-tick power
 * draw.
 *
 * <p>The original item input rule is {@code stack.stackSize >= recipe.inputItem[i].stacksize}, and
 * the recipe consumes that many items; the port keeps the explicit counts for the same reason.
 * Chance outputs roll independently for every item of the stack, like
 * {@code GenericRecipes.ChanceOutput.collapse}. One weighted group ({@code ChanceOutputMulti},
 * JSON {@code weighted_item_output}) may precede the plain item outputs: exactly one candidate
 * is picked by weight, like the original weighted pick, and its slot must be empty to run.
 * The internal name ({@code chem.hydrogen}) is kept for documentation and lookup even though
 * the port stores the recipe id in the machine.</p>
 */
public class ChemicalPlantRecipe implements Recipe<Container> {
    public static final int MAX_ITEM_INPUTS = 3;
    public static final int MAX_FLUID_INPUTS = 3;
    public static final int MAX_ITEM_OUTPUTS = 3;
    public static final int MAX_FLUID_OUTPUTS = 3;

    private final ResourceLocation id;
    private final String name;
    private final ItemInput[] itemInputs;
    private final FluidInput[] fluidInputs;
    private final ItemOutput[] itemOutputs;
    private final WeightedOutput[] weightedOutputs;
    private final FluidOutput[] fluidOutputs;
    private final int duration;
    private final long power;
    @Nullable private final String pool;

    public ChemicalPlantRecipe(ResourceLocation id, String name, ItemInput[] itemInputs, FluidInput[] fluidInputs,
                               ItemOutput[] itemOutputs, FluidOutput[] fluidOutputs, int duration, long power,
                               @Nullable String pool) {
        this(id, name, itemInputs, fluidInputs, itemOutputs, new WeightedOutput[0], fluidOutputs, duration, power, pool);
    }

    public ChemicalPlantRecipe(ResourceLocation id, String name, ItemInput[] itemInputs, FluidInput[] fluidInputs,
                               ItemOutput[] itemOutputs, WeightedOutput[] weightedOutputs, FluidOutput[] fluidOutputs,
                               int duration, long power, @Nullable String pool) {
        if (itemInputs.length > MAX_ITEM_INPUTS) throw new IllegalArgumentException("Chemical plant recipes take at most three item inputs");
        if (fluidInputs.length > MAX_FLUID_INPUTS) throw new IllegalArgumentException("Chemical plant recipes take at most three fluid inputs");
        if (itemOutputs.length > MAX_ITEM_OUTPUTS) throw new IllegalArgumentException("Chemical plant recipes produce at most three item outputs");
        if (fluidOutputs.length > MAX_FLUID_OUTPUTS) throw new IllegalArgumentException("Chemical plant recipes produce at most three fluid outputs");
        if (weightedOutputs.length > 0 && itemOutputs.length + 1 > MAX_ITEM_OUTPUTS) throw new IllegalArgumentException("Chemical plant weighted output takes one output slot");
        for (WeightedOutput weighted : weightedOutputs) {
            if (weighted.weight() < 1) throw new IllegalArgumentException("Chemical plant weighted output weight must be positive");
            if (weighted.stack().isEmpty()) throw new IllegalArgumentException("Chemical plant weighted output is empty");
        }
        if (itemInputs.length + fluidInputs.length == 0) throw new IllegalArgumentException("Chemical plant recipe has no inputs");
        if (itemOutputs.length + weightedOutputs.length + fluidOutputs.length == 0) throw new IllegalArgumentException("Chemical plant recipe has no outputs");
        if (duration < 1) throw new IllegalArgumentException("Chemical plant recipe duration must be positive");
        if (power < 0) throw new IllegalArgumentException("Chemical plant recipe power must not be negative");

        this.id = id;
        this.name = name;
        this.itemInputs = itemInputs.clone();
        this.fluidInputs = fluidInputs.clone();
        this.itemOutputs = itemOutputs.clone();
        this.weightedOutputs = weightedOutputs.clone();
        this.fluidOutputs = fluidOutputs.clone();
        this.duration = duration;
        this.power = power;
        this.pool = pool;
    }

    public String name() { return this.name; }
    public int itemInputCount() { return this.itemInputs.length; }
    public int fluidInputCount() { return this.fluidInputs.length; }
    public int itemOutputCount() { return this.itemOutputs.length; }
    public int fluidOutputCount() { return this.fluidOutputs.length; }
    public ItemInput itemInput(int index) { return this.itemInputs[index]; }
    public FluidInput fluidInput(int index) { return this.fluidInputs[index]; }
    public ItemOutput itemOutput(int index) { return this.itemOutputs[index]; }
    public FluidOutput fluidOutput(int index) { return this.fluidOutputs[index]; }

    /** Candidates of the single weighted group, or empty when the recipe has none. */
    public int weightedOutputCount() { return this.weightedOutputs.length; }
    public WeightedOutput weightedOutput(int index) { return this.weightedOutputs[index]; }
    public int weightedTotal() {
        int total = 0;
        for (WeightedOutput weighted : this.weightedOutputs) total += weighted.weight();
        return total;
    }

    /** {@code ChanceOutputMulti.collapse}: pick exactly one candidate by weight. */
    public ItemStack collapseWeighted(RandomSource random) {
        if (this.weightedOutputs.length == 0) return ItemStack.EMPTY;
        int roll = random.nextInt(this.weightedTotal());
        int cursor = 0;
        for (WeightedOutput weighted : this.weightedOutputs) {
            cursor += weighted.weight();
            if (roll < cursor) return weighted.stack().copy();
        }
        return this.weightedOutputs[this.weightedOutputs.length - 1].stack().copy();
    }

    public int duration() { return this.duration; }
    public long power() { return this.power; }
    @Nullable public String pool() { return this.pool; }

    @Override public boolean matches(Container container, Level level) {
        if (container.getContainerSize() < this.itemInputs.length) return false;
        for (int i = 0; i < this.itemInputs.length; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.getCount() < this.itemInputs[i].count() || !this.itemInputs[i].ingredient().test(stack)) return false;
        }
        return true;
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) {
        return this.itemOutputs.length == 0 ? ItemStack.EMPTY : this.itemOutputs[0].stack().copy();
    }

    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (ItemInput input : this.itemInputs) ingredients.add(input.ingredient());
        return ingredients;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return ChemicalPlantRegistration.CHEMICAL_PLANT_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ChemicalPlantRegistration.CHEMICAL_PLANT_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<ChemicalPlantRecipe> {
        @Override public ChemicalPlantRecipe fromJson(ResourceLocation id, JsonObject json) {
            String name = GsonHelper.getAsString(json, "name", id.getPath());
            ItemInput[] itemInputs = readItemInputs(json);
            FluidInput[] fluidInputs = readFluidInputs(json);
            ItemOutput[] itemOutputs = readItemOutputs(json);
            WeightedOutput[] weightedOutputs = readWeightedOutputs(json);
            FluidOutput[] fluidOutputs = readFluidOutputs(json);
            int duration = GsonHelper.getAsInt(json, "duration");
            long power = GsonHelper.getAsLong(json, "power");
            String pool = json.has("pool") ? GsonHelper.getAsString(json, "pool") : null;
            return new ChemicalPlantRecipe(id, name, itemInputs, fluidInputs, itemOutputs, weightedOutputs, fluidOutputs, duration, power, pool);
        }

        private static ItemInput[] readItemInputs(JsonObject json) {
            if (!json.has("item_inputs")) return new ItemInput[0];
            JsonArray array = GsonHelper.getAsJsonArray(json, "item_inputs");
            if (array.size() > MAX_ITEM_INPUTS) throw new JsonSyntaxException("Chemical plant recipes take at most three item inputs");
            ItemInput[] inputs = new ItemInput[array.size()];
            for (int i = 0; i < array.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(array.get(i), "item_inputs[" + i + "]");
                if (!entry.has("ingredient")) throw new JsonSyntaxException("Chemical plant item input " + i + " is missing its ingredient");
                Ingredient ingredient = Ingredient.fromJson(entry.get("ingredient"));
                if (ingredient.isEmpty()) throw new JsonSyntaxException("Chemical plant item input " + i + " is empty");
                int count = GsonHelper.getAsInt(entry, "count", 1);
                if (count < 1 || count > 64) throw new JsonSyntaxException("Chemical plant item input " + i + " has an invalid count");
                inputs[i] = new ItemInput(ingredient, count);
            }
            return inputs;
        }

        private static FluidInput[] readFluidInputs(JsonObject json) {
            if (!json.has("fluid_inputs")) return new FluidInput[0];
            JsonArray array = GsonHelper.getAsJsonArray(json, "fluid_inputs");
            if (array.size() > MAX_FLUID_INPUTS) throw new JsonSyntaxException("Chemical plant recipes take at most three fluid inputs");
            FluidInput[] inputs = new FluidInput[array.size()];
            for (int i = 0; i < array.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(array.get(i), "fluid_inputs[" + i + "]");
                int amount = GsonHelper.getAsInt(entry, "amount");
                int pressure = GsonHelper.getAsInt(entry, "pressure", 0);
                if (amount < 1) throw new JsonSyntaxException("Chemical plant fluid input " + i + " has an invalid amount");
                if (pressure < 0 || pressure > 5) throw new JsonSyntaxException("Chemical plant fluid input " + i + " has an invalid pressure");
                inputs[i] = new FluidInput(readFluid(entry), amount, pressure);
            }
            return inputs;
        }

        private static ItemOutput[] readItemOutputs(JsonObject json) {
            if (!json.has("item_outputs")) return new ItemOutput[0];
            JsonArray array = GsonHelper.getAsJsonArray(json, "item_outputs");
            if (array.size() > MAX_ITEM_OUTPUTS) throw new JsonSyntaxException("Chemical plant recipes produce at most three item outputs");
            ItemOutput[] outputs = new ItemOutput[array.size()];
            for (int i = 0; i < array.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(array.get(i), "item_outputs[" + i + "]");
                ItemStack stack = ShapedRecipe.itemStackFromJson(entry);
                if (stack.isEmpty()) throw new JsonSyntaxException("Chemical plant item output " + i + " is empty");
                float chance = GsonHelper.getAsFloat(entry, "chance", 1F);
                if (chance <= 0F || chance > 1F) throw new JsonSyntaxException("Chemical plant item output " + i + " has an invalid chance");
                outputs[i] = new ItemOutput(stack, chance);
            }
            return outputs;
        }

        private static WeightedOutput[] readWeightedOutputs(JsonObject json) {
            if (!json.has("weighted_item_output")) return new WeightedOutput[0];
            JsonArray array = GsonHelper.getAsJsonArray(json, "weighted_item_output");
            WeightedOutput[] outputs = new WeightedOutput[array.size()];
            for (int i = 0; i < array.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(array.get(i), "weighted_item_output[" + i + "]");
                ItemStack stack = ShapedRecipe.itemStackFromJson(entry);
                if (stack.isEmpty()) throw new JsonSyntaxException("Chemical plant weighted output " + i + " is empty");
                int weight = GsonHelper.getAsInt(entry, "weight");
                if (weight < 1) throw new JsonSyntaxException("Chemical plant weighted output " + i + " has an invalid weight");
                outputs[i] = new WeightedOutput(stack, weight);
            }
            return outputs;
        }

        private static FluidOutput[] readFluidOutputs(JsonObject json) {
            if (!json.has("fluid_outputs")) return new FluidOutput[0];
            JsonArray array = GsonHelper.getAsJsonArray(json, "fluid_outputs");
            if (array.size() > MAX_FLUID_OUTPUTS) throw new JsonSyntaxException("Chemical plant recipes produce at most three fluid outputs");
            FluidOutput[] outputs = new FluidOutput[array.size()];
            for (int i = 0; i < array.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(array.get(i), "fluid_outputs[" + i + "]");
                int amount = GsonHelper.getAsInt(entry, "amount");
                int pressure = GsonHelper.getAsInt(entry, "pressure", 0);
                if (amount < 1) throw new JsonSyntaxException("Chemical plant fluid output " + i + " has an invalid amount");
                if (pressure < 0 || pressure > 5) throw new JsonSyntaxException("Chemical plant fluid output " + i + " has an invalid pressure");
                outputs[i] = new FluidOutput(readFluid(entry), amount, pressure);
            }
            return outputs;
        }

        @Override public ChemicalPlantRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            String name = buffer.readUtf();
            ItemInput[] itemInputs = new ItemInput[buffer.readVarInt()];
            for (int i = 0; i < itemInputs.length; i++) itemInputs[i] = new ItemInput(Ingredient.fromNetwork(buffer), buffer.readVarInt());
            FluidInput[] fluidInputs = new FluidInput[buffer.readVarInt()];
            for (int i = 0; i < fluidInputs.length; i++) fluidInputs[i] = new FluidInput(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt(), buffer.readVarInt());
            ItemOutput[] itemOutputs = new ItemOutput[buffer.readVarInt()];
            for (int i = 0; i < itemOutputs.length; i++) itemOutputs[i] = new ItemOutput(buffer.readItem(), buffer.readFloat());
            WeightedOutput[] weightedOutputs = new WeightedOutput[buffer.readVarInt()];
            for (int i = 0; i < weightedOutputs.length; i++) weightedOutputs[i] = new WeightedOutput(buffer.readItem(), buffer.readVarInt());
            FluidOutput[] fluidOutputs = new FluidOutput[buffer.readVarInt()];
            for (int i = 0; i < fluidOutputs.length; i++) fluidOutputs[i] = new FluidOutput(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt(), buffer.readVarInt());
            int duration = buffer.readVarInt();
            long power = buffer.readVarLong();
            String pool = buffer.readUtf();
            return new ChemicalPlantRecipe(id, name, itemInputs, fluidInputs, itemOutputs, weightedOutputs, fluidOutputs, duration, power,
                    pool.isEmpty() ? null : pool);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ChemicalPlantRecipe recipe) {
            buffer.writeUtf(recipe.name);
            buffer.writeVarInt(recipe.itemInputs.length);
            for (ItemInput input : recipe.itemInputs) {
                input.ingredient().toNetwork(buffer);
                buffer.writeVarInt(input.count());
            }
            buffer.writeVarInt(recipe.fluidInputs.length);
            for (FluidInput input : recipe.fluidInputs) {
                buffer.writeUtf(input.fluid().getName());
                buffer.writeVarInt(input.amount());
                buffer.writeVarInt(input.pressure());
            }
            buffer.writeVarInt(recipe.itemOutputs.length);
            for (ItemOutput output : recipe.itemOutputs) {
                buffer.writeItem(output.stack());
                buffer.writeFloat(output.chance());
            }
            buffer.writeVarInt(recipe.weightedOutputs.length);
            for (WeightedOutput output : recipe.weightedOutputs) {
                buffer.writeItem(output.stack());
                buffer.writeVarInt(output.weight());
            }
            buffer.writeVarInt(recipe.fluidOutputs.length);
            for (FluidOutput output : recipe.fluidOutputs) {
                buffer.writeUtf(output.fluid().getName());
                buffer.writeVarInt(output.amount());
                buffer.writeVarInt(output.pressure());
            }
            buffer.writeVarInt(recipe.duration);
            buffer.writeVarLong(recipe.power);
            buffer.writeUtf(recipe.pool == null ? "" : recipe.pool);
        }
    }

    /** Resolves {@code {"fluid": "WATER"}}; unknown fluids are rejected. */
    static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
        return fluid;
    }

    /** One positional item input and how many items one operation consumes. */
    public record ItemInput(Ingredient ingredient, int count) { }

    /** One fluid input; pressure follows the original 0..5 bucket. */
    public record FluidInput(HbmFluid fluid, int amount, int pressure) { }

    /** One item output with the original per-item chance; {@code 1} means deterministic. */
    public record ItemOutput(ItemStack stack, float chance) {
        public ItemOutput {
            stack = stack.copy();
        }

        /** {@code GenericRecipes.ChanceOutput.collapse}: roll every item of the stack separately. */
        public ItemStack collapse(RandomSource random) {
            if (this.chance >= 1F) return this.stack.copy();
            int size = 0;
            for (int i = 0; i < this.stack.getCount(); i++) if (random.nextFloat() <= this.chance) size++;
            if (size <= 0) return ItemStack.EMPTY;
            ItemStack result = this.stack.copy();
            result.setCount(size);
            return result;
        }
    }

    /** One candidate of the weighted group; exactly one candidate is picked per operation. */
    public record WeightedOutput(ItemStack stack, int weight) {
        public WeightedOutput {
            stack = stack.copy();
        }
    }

    /** One fluid output; pressure follows the original 0..5 bucket. */
    public record FluidOutput(HbmFluid fluid, int amount, int pressure) { }

    @Override public String toString() {
        return "ChemicalPlantRecipe[" + this.id + ", " + this.name + ", " + this.duration + "t, " + this.power + "HE/t]";
    }
}
