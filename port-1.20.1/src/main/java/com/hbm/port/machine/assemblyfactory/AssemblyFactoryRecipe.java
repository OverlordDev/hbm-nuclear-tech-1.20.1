package com.hbm.port.machine.assemblyfactory;

import com.google.gson.JsonArray;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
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
 * Port of the {@code GenericRecipe} shape used by {@code AssemblyMachineRecipes}, registered as the
 * separate {@code hbm:assembly_factory} type.
 *
 * <p>The original assembly machine and assembly factory share one {@code GenericRecipes} table.
 * This port keeps the already-shipped {@code hbm:assembly} set untouched (its tests pin the exact
 * count) and gives the factory its own type with the same JSON shape, the same positional input
 * matching, the same {@code duration}/{@code power} fields and the same {@code pool}/{@code group}
 * rules. The factory set contains every original recipe whose items, tags and fluids exist in this
 * port; the skipped list is in {@code merge/assemblyfactory/NOTES.md}.</p>
 */
public class AssemblyFactoryRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final NonNullList<Ingredient> inputs;
    private final int[] counts;
    private final ItemStack output;
    private final int duration;
    private final long power;
    @Nullable private final String pool;
    @Nullable private final String group;
    @Nullable private final HbmFluid inputFluid;
    private final int inputFluidAmount;
    @Nullable private final HbmFluid outputFluid;
    private final int outputFluidAmount;

    public AssemblyFactoryRecipe(ResourceLocation id, NonNullList<Ingredient> inputs, int[] counts, ItemStack output,
                                 int duration, long power, @Nullable String pool, @Nullable String group,
                                 @Nullable HbmFluid inputFluid, int inputFluidAmount,
                                 @Nullable HbmFluid outputFluid, int outputFluidAmount) {
        if (inputs.isEmpty() || inputs.size() > 12) throw new IllegalArgumentException("Factory recipes need one to twelve item inputs");
        if (counts.length != inputs.size()) throw new IllegalArgumentException("Factory recipe input counts do not match the inputs");
        if (output.isEmpty()) throw new IllegalArgumentException("Factory recipe output is empty");
        if (duration < 1) throw new IllegalArgumentException("Factory recipe duration must be positive");
        if (power < 0) throw new IllegalArgumentException("Factory recipe power must not be negative");
        this.id = id;
        this.inputs = inputs;
        this.counts = counts;
        this.output = output.copy();
        this.duration = duration;
        this.power = power;
        this.pool = pool;
        this.group = group;
        this.inputFluid = inputFluid;
        this.inputFluidAmount = inputFluidAmount;
        this.outputFluid = outputFluid;
        this.outputFluidAmount = outputFluidAmount;
    }

    public int inputCount() { return this.inputs.size(); }
    public Ingredient input(int index) { return this.inputs.get(index); }
    public int count(int index) { return this.counts[index]; }
    public ItemStack output() { return this.output.copy(); }
    public int duration() { return this.duration; }
    public long power() { return this.power; }
    @Nullable public String pool() { return this.pool; }
    @Nullable public String group() { return this.group; }
    /** Recipe fluid input, {@code null} for the fluid-less recipes like the original module tanks. */
    @Nullable public HbmFluid inputFluid() { return this.inputFluid; }
    public int inputFluidAmount() { return this.inputFluidAmount; }
    @Nullable public HbmFluid outputFluid() { return this.outputFluid; }
    public int outputFluidAmount() { return this.outputFluidAmount; }

    /** Positional item matching with the original "at least the recipe count" rule. */
    public boolean matchesInputs(Container container) {
        if (container.getContainerSize() < this.inputs.size()) return false;
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.getCount() < this.counts[i] || !this.inputs.get(i).test(stack)) return false;
        }
        return true;
    }

    @Override public boolean matches(Container container, Level level) { return matchesInputs(container); }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.output.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return this.inputs; }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return AssemblyFactoryRegistration.FACTORY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return AssemblyFactoryRegistration.FACTORY_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<AssemblyFactoryRecipe> {
        @Override public AssemblyFactoryRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonArray inputArray = GsonHelper.getAsJsonArray(json, "inputs");
            if (inputArray.size() < 1 || inputArray.size() > 12) throw new JsonSyntaxException("Factory recipes require one to twelve inputs");

            NonNullList<Ingredient> inputs = NonNullList.withSize(inputArray.size(), Ingredient.EMPTY);
            int[] counts = new int[inputArray.size()];
            for (int i = 0; i < inputArray.size(); i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(inputArray.get(i), "input " + i);
                if (!entry.has("ingredient")) throw new JsonSyntaxException("Factory input " + i + " is missing its ingredient");
                inputs.set(i, Ingredient.fromJson(entry.get("ingredient")));
                counts[i] = GsonHelper.getAsInt(entry, "count", 1);
                if (counts[i] < 1 || counts[i] > 64) throw new JsonSyntaxException("Factory input " + i + " has an invalid count");
            }

            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            if (output.isEmpty()) throw new JsonSyntaxException("Factory recipe output is empty");
            int duration = GsonHelper.getAsInt(json, "duration");
            long power = GsonHelper.getAsLong(json, "power", 0L);
            String pool = json.has("pool") ? GsonHelper.getAsString(json, "pool") : null;
            String group = json.has("group") ? GsonHelper.getAsString(json, "group") : null;
            HbmFluid inputFluid = null;
            int inputFluidAmount = 0;
            if (json.has("fluid_input")) {
                JsonObject entry = GsonHelper.getAsJsonObject(json, "fluid_input");
                inputFluid = HbmFluids.fromName(GsonHelper.getAsString(entry, "fluid"));
                inputFluidAmount = GsonHelper.getAsInt(entry, "amount");
                if (inputFluid == HbmFluids.NONE || inputFluidAmount < 1) throw new JsonSyntaxException("Factory fluid input is invalid");
            }
            HbmFluid outputFluid = null;
            int outputFluidAmount = 0;
            if (json.has("fluid_output")) {
                JsonObject entry = GsonHelper.getAsJsonObject(json, "fluid_output");
                outputFluid = HbmFluids.fromName(GsonHelper.getAsString(entry, "fluid"));
                outputFluidAmount = GsonHelper.getAsInt(entry, "amount");
                if (outputFluid == HbmFluids.NONE || outputFluidAmount < 1) throw new JsonSyntaxException("Factory fluid output is invalid");
            }
            return new AssemblyFactoryRecipe(id, inputs, counts, output, duration, power, pool, group,
                    inputFluid, inputFluidAmount, outputFluid, outputFluidAmount);
        }

        @Override public AssemblyFactoryRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            if (size < 1 || size > 12) throw new IllegalArgumentException("Invalid factory input count " + size);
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
            HbmFluid inputFluid = HbmFluids.fromId(buffer.readVarInt());
            int inputFluidAmount = buffer.readVarInt();
            HbmFluid outputFluid = HbmFluids.fromId(buffer.readVarInt());
            int outputFluidAmount = buffer.readVarInt();
            return new AssemblyFactoryRecipe(id, inputs, counts, output, duration, power,
                    pool.isEmpty() ? null : pool, group.isEmpty() ? null : group,
                    inputFluid == HbmFluids.NONE ? null : inputFluid, inputFluidAmount,
                    outputFluid == HbmFluids.NONE ? null : outputFluid, outputFluidAmount);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, AssemblyFactoryRecipe recipe) {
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
            buffer.writeVarInt(recipe.inputFluid == null ? 0 : recipe.inputFluid.getId());
            buffer.writeVarInt(recipe.inputFluidAmount);
            buffer.writeVarInt(recipe.outputFluid == null ? 0 : recipe.outputFluid.getId());
            buffer.writeVarInt(recipe.outputFluidAmount);
        }
    }

    @Override public String toString() {
        return "AssemblyFactoryRecipe[" + this.id + ", inputs=" + Arrays.toString(this.counts) + ", output=" + this.output + "]";
    }
}
