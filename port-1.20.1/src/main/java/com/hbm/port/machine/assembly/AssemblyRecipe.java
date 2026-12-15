package com.hbm.port.machine.assembly;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.fluid.container.FluidContainerItem;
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
 * up to 12 positional item inputs with counts, one item output, one fluid input, one fluid
 * output, a duration and a per-tick power draw, following the {@code hbm:assembly_factory}
 * serializer precedent. Fluid amounts are per completed operation and pressure is always 0,
 * exactly like the original {@code new FluidStack(type, amount)} assembly registrations.
 *
 * <p>{@code fluid_input_ex} carries the original {@code inputFluidsEx} expensive-mode alternate
 * (only {@code ass.pwrheatex} has one): with {@code GeneralConfig.enableExpensiveMode} on
 * ({@code HbmConfig.enableExpensiveMode()}, default off as in the original) the expensive fluid
 * replaces the normal one, exactly like {@code GenericRecipe.inputFluidsEx};
 * {@link #effectiveInputFluid()} / {@link #effectiveInputFluidAmount()} are what the machine
 * consumes. {@code inputItemsEx} alternates remain dropped as before (no per-recipe data).</p>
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
    @Nullable private final HbmFluid inputFluid;
    private final int inputFluidAmount;
    @Nullable private final HbmFluid outputFluid;
    private final int outputFluidAmount;
    @Nullable private final HbmFluid inputFluidEx;
    private final int inputFluidExAmount;

    public AssemblyRecipe(ResourceLocation id, NonNullList<Ingredient> inputs, int[] counts, ItemStack output,
                          int duration, long power, @Nullable String pool, @Nullable String group) {
        this(id, inputs, counts, output, duration, power, pool, group, null, 0, null, 0, null, 0);
    }

    public AssemblyRecipe(ResourceLocation id, NonNullList<Ingredient> inputs, int[] counts, ItemStack output,
                          int duration, long power, @Nullable String pool, @Nullable String group,
                          @Nullable HbmFluid inputFluid, int inputFluidAmount,
                          @Nullable HbmFluid outputFluid, int outputFluidAmount,
                          @Nullable HbmFluid inputFluidEx, int inputFluidExAmount) {
        if (inputs.isEmpty() || inputs.size() > 12) throw new IllegalArgumentException("Assembly recipes need one to twelve item inputs");
        if (counts.length != inputs.size()) throw new IllegalArgumentException("Assembly recipe input counts do not match the inputs");
        if (output.isEmpty()) throw new IllegalArgumentException("Assembly recipe output is empty");
        if (duration < 1) throw new IllegalArgumentException("Assembly recipe duration must be positive");
        if (power < 0) throw new IllegalArgumentException("Assembly recipe power must not be negative");
        checkFluid(inputFluid, inputFluidAmount, "input");
        checkFluid(outputFluid, outputFluidAmount, "output");
        checkFluid(inputFluidEx, inputFluidExAmount, "expensive input");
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
        this.inputFluidEx = inputFluidEx;
        this.inputFluidExAmount = inputFluidExAmount;
    }

    private static void checkFluid(@Nullable HbmFluid fluid, int amount, String role) {
        if (fluid == null && amount != 0) throw new IllegalArgumentException("Assembly " + role + " fluid amount without a fluid");
        if (fluid != null && (fluid == HbmFluids.NONE || amount < 1)) throw new IllegalArgumentException("Assembly " + role + " fluid is invalid");
    }

    public int inputCount() { return inputs.size(); }
    public Ingredient input(int index) { return inputs.get(index); }
    public int count(int index) { return counts[index]; }
    public ItemStack output() { return output.copy(); }
    public int duration() { return duration; }
    public long power() { return power; }
    @Nullable public String pool() { return pool; }
    @Nullable public String group() { return group; }
    /** Recipe fluid input consumed per operation, {@code null} for fluid-less recipes. */
    @Nullable public HbmFluid inputFluid() { return inputFluid; }
    public int inputFluidAmount() { return inputFluidAmount; }
    /** Recipe fluid output produced per operation, {@code null} for fluid-less recipes. */
    @Nullable public HbmFluid outputFluid() { return outputFluid; }
    public int outputFluidAmount() { return outputFluidAmount; }
    /** Expensive-mode alternate fluid input ({@code inputFluidsEx}). */
    @Nullable public HbmFluid inputFluidEx() { return inputFluidEx; }
    public int inputFluidExAmount() { return inputFluidExAmount; }

    /** The fluid the machine actually consumes: the expensive alternate when expensive mode is on and one is set. */
    @Nullable public HbmFluid effectiveInputFluid() {
        return HbmConfig.enableExpensiveMode() && inputFluidEx != null ? inputFluidEx : inputFluid;
    }

    /** The amount of {@link #effectiveInputFluid()} consumed per operation. */
    public int effectiveInputFluidAmount() {
        return HbmConfig.enableExpensiveMode() && inputFluidEx != null ? inputFluidExAmount : inputFluidAmount;
    }

    /**
     * One positional input. A full fluid-container input in a fluid-output recipe must carry
     * that output fluid: the port encodes a packaged fluid in the stack NBT
     * ({@link FluidContainerItem}), which a 1.20.1 {@link Ingredient} cannot test, and the
     * original unpackage templates key the input pack by exactly this fluid.
     */
    public boolean matchesInput(int index, ItemStack stack, boolean checkCount) {
        if (checkCount && stack.getCount() < counts[index]) return false;
        if (!inputs.get(index).test(stack)) return false;
        return outputFluid == null || !(stack.getItem() instanceof FluidContainerItem)
                || FluidContainerItem.getFluid(stack) == outputFluid;
    }

    /** Positional item matching with the original "at least the recipe count" rule. */
    public boolean matchesInputs(Container container) {
        if (container.getContainerSize() < inputs.size()) return false;
        for (int i = 0; i < inputs.size(); i++) {
            if (!matchesInput(i, container.getItem(i), true)) return false;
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
            HbmFluid inputFluid = readFluid(json, "fluid_input");
            int inputAmount = readFluidAmount(json, "fluid_input", inputFluid);
            HbmFluid outputFluid = readFluid(json, "fluid_output");
            int outputAmount = readFluidAmount(json, "fluid_output", outputFluid);
            HbmFluid inputFluidEx = readFluid(json, "fluid_input_ex");
            int inputExAmount = readFluidAmount(json, "fluid_input_ex", inputFluidEx);
            return new AssemblyRecipe(id, inputs, counts, output, duration, power, pool, group,
                    inputFluid, inputAmount, outputFluid, outputAmount, inputFluidEx, inputExAmount);
        }

        private static HbmFluid readFluid(JsonObject json, String key) {
            if (!json.has(key)) return null;
            JsonObject entry = GsonHelper.getAsJsonObject(json, key);
            HbmFluid fluid = HbmFluids.fromName(GsonHelper.getAsString(entry, "fluid"));
            if (fluid == HbmFluids.NONE) throw new JsonSyntaxException("Assembly " + key + " names an unknown or unported fluid");
            return fluid;
        }

        private static int readFluidAmount(JsonObject json, String key, @Nullable HbmFluid fluid) {
            if (fluid == null) return 0;
            int amount = GsonHelper.getAsInt(GsonHelper.getAsJsonObject(json, key), "amount");
            if (amount < 1) throw new JsonSyntaxException("Assembly " + key + " has an invalid amount");
            return amount;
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
            HbmFluid inputFluid = HbmFluids.fromId(buffer.readVarInt());
            int inputAmount = buffer.readVarInt();
            HbmFluid outputFluid = HbmFluids.fromId(buffer.readVarInt());
            int outputAmount = buffer.readVarInt();
            HbmFluid inputFluidEx = HbmFluids.fromId(buffer.readVarInt());
            int inputExAmount = buffer.readVarInt();
            return new AssemblyRecipe(id, inputs, counts, output, duration, power,
                    pool.isEmpty() ? null : pool, group.isEmpty() ? null : group,
                    inputFluid == HbmFluids.NONE ? null : inputFluid, inputAmount,
                    outputFluid == HbmFluids.NONE ? null : outputFluid, outputAmount,
                    inputFluidEx == HbmFluids.NONE ? null : inputFluidEx, inputExAmount);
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
            buffer.writeVarInt(recipe.inputFluid == null ? 0 : recipe.inputFluid.getId());
            buffer.writeVarInt(recipe.inputFluidAmount);
            buffer.writeVarInt(recipe.outputFluid == null ? 0 : recipe.outputFluid.getId());
            buffer.writeVarInt(recipe.outputFluidAmount);
            buffer.writeVarInt(recipe.inputFluidEx == null ? 0 : recipe.inputFluidEx.getId());
            buffer.writeVarInt(recipe.inputFluidExAmount);
        }
    }

    @Override public String toString() {
        return "AssemblyRecipe[" + id + ", inputs=" + Arrays.toString(counts) + ", output=" + output
                + ", fluidIn=" + inputFluid + "x" + inputFluidAmount
                + ", fluidOut=" + outputFluid + "x" + outputFluidAmount + "]";
    }
}
