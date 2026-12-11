package com.hbm.port.machine.assembly;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.Arrays;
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
 * Port of the item/fluid/output shape of {@code GenericRecipe} used by the assembly machine:
 * up to 12 positional item inputs with counts, one item output, a duration and a per-tick power
 * draw. The original also allowed one fluid input and one fluid output; none of the recipes whose
 * ingredients exist in this port use fluids, so no fluid fields are carried here.
 */
public class AssemblyRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final NonNullList<Ingredient> inputs;
    private final int[] counts;
    private final ItemStack output;
    private final int duration;
    private final long power;
    @Nullable private final String pool;
    @Nullable private final String group;

    public AssemblyRecipe(ResourceLocation id, NonNullList<Ingredient> inputs, int[] counts, ItemStack output,
                          int duration, long power, @Nullable String pool, @Nullable String group) {
        if (inputs.isEmpty() || inputs.size() > 12) throw new IllegalArgumentException("Assembly recipes need one to twelve item inputs");
        if (counts.length != inputs.size()) throw new IllegalArgumentException("Assembly recipe input counts do not match the inputs");
        if (output.isEmpty()) throw new IllegalArgumentException("Assembly recipe output is empty");
        if (duration < 1) throw new IllegalArgumentException("Assembly recipe duration must be positive");
        if (power < 0) throw new IllegalArgumentException("Assembly recipe power must not be negative");
        this.id = id;
        this.inputs = inputs;
        this.counts = counts;
        this.output = output.copy();
        this.duration = duration;
        this.power = power;
        this.pool = pool;
        this.group = group;
    }

    public int inputCount() { return inputs.size(); }
    public Ingredient input(int index) { return inputs.get(index); }
    public int count(int index) { return counts[index]; }
    public ItemStack output() { return output.copy(); }
    public int duration() { return duration; }
    public long power() { return power; }
    @Nullable public String pool() { return pool; }
    @Nullable public String group() { return group; }

    /** Positional item matching with the original "at least the recipe count" rule. */
    public boolean matchesInputs(Container container) {
        if (container.getContainerSize() < inputs.size()) return false;
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.getCount() < counts[i] || !inputs.get(i).test(stack)) return false;
        }
        return true;
    }

    @Override public boolean matches(Container container, Level level) { return matchesInputs(container); }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return output.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return inputs; }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return AssemblyRegistration.ASSEMBLY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return AssemblyRegistration.ASSEMBLY_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<AssemblyRecipe> {
        @Override public AssemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray inputArray = GsonHelper.getAsJsonArray(json, "inputs");
            if (inputArray.size() < 1 || inputArray.size() > 12) throw new JsonSyntaxException("Assembly recipes require one to twelve inputs");

            NonNullList<Ingredient> inputs = NonNullList.withSize(inputArray.size(), Ingredient.EMPTY);
            int[] counts = new int[inputArray.size()];
            for (int i = 0; i < inputArray.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(inputArray.get(i), "input " + i);
                if (!entry.has("ingredient")) throw new JsonSyntaxException("Assembly input " + i + " is missing its ingredient");
                inputs.set(i, Ingredient.fromJson(entry.get("ingredient")));
                counts[i] = GsonHelper.getAsInt(entry, "count", 1);
                if (counts[i] < 1 || counts[i] > 64) throw new JsonSyntaxException("Assembly input " + i + " has an invalid count");
            }

            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            if (output.isEmpty()) throw new JsonSyntaxException("Assembly recipe output is empty");
            int duration = GsonHelper.getAsInt(json, "duration");
            long power = GsonHelper.getAsLong(json, "power", 0L);
            String pool = json.has("pool") ? GsonHelper.getAsString(json, "pool") : null;
            String group = json.has("group") ? GsonHelper.getAsString(json, "group") : null;
            return new AssemblyRecipe(id, inputs, counts, output, duration, power, pool, group);
        }

        @Override public AssemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            if (size < 1 || size > 12) throw new IllegalArgumentException("Invalid assembly input count " + size);
            NonNullList<Ingredient> inputs = NonNullList.withSize(size, Ingredient.EMPTY);
            int[] counts = new int[size];
            for (int i = 0; i < size; i++) {
                inputs.set(i, Ingredient.fromNetwork(buffer));
                counts[i] = buffer.readVarInt();
            }
            ItemStack output = buffer.readItem();
            int duration = buffer.readVarInt();
            long power = buffer.readLong();
            String pool = buffer.readUtf();
            String group = buffer.readUtf();
            return new AssemblyRecipe(id, inputs, counts, output, duration, power,
                    pool.isEmpty() ? null : pool, group.isEmpty() ? null : group);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, AssemblyRecipe recipe) {
            buffer.writeVarInt(recipe.inputCount());
            for (int i = 0; i < recipe.inputCount(); i++) {
                recipe.input(i).toNetwork(buffer);
                buffer.writeVarInt(recipe.count(i));
            }
            buffer.writeItem(recipe.output);
            buffer.writeVarInt(recipe.duration);
            buffer.writeLong(recipe.power);
            buffer.writeUtf(recipe.pool == null ? "" : recipe.pool);
            buffer.writeUtf(recipe.group == null ? "" : recipe.group);
        }
    }

    @Override public String toString() {
        return "AssemblyRecipe[" + id + ", inputs=" + Arrays.toString(counts) + ", output=" + output + "]";
    }
}
