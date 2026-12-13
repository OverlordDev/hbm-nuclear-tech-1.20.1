package com.hbm.port.machine.pyrocoker;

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
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * One pyrolysis entry, port of {@code PyroOvenRecipes.PyroOvenRecipe}.
 *
 * <p>The original recipe object has exactly one optional fluid and item input and one optional
 * fluid and item output plus a duration in ticks; every field is optional and the machine's
 * {@code doesRecipeMatch}/{@code canProcess} pair tests them one by one. That shape is kept here.
 * Note that the original has only <i>one</i> {@code outputFluid} field: the "soot from tar" entry
 * calls {@code out(HYDROGEN)} and then {@code out(CARBONDIOXIDE)}, so the second call overwrites
 * the first and the effective recipe only produces carbon dioxide. The port keeps that effective
 * recipe, not the lost hydrogen output.</p>
 */
public class PyroOvenRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final int duration;
    @Nullable private final Ingredient inputItem;
    private final int inputItemCount;
    @Nullable private final FluidAmount inputFluid;
    private final ItemStack outputItem;
    @Nullable private final FluidAmount outputFluid;

    public PyroOvenRecipe(ResourceLocation id, int duration, @Nullable Ingredient inputItem, int inputItemCount,
            @Nullable FluidAmount inputFluid, ItemStack outputItem, @Nullable FluidAmount outputFluid) {
        if (duration <= 0) throw new IllegalArgumentException("Pyrolysis recipe duration must be positive");
        if (inputItem == null && inputFluid == null) throw new IllegalArgumentException("Pyrolysis recipe needs an input");
        if (inputItemCount <= 0) throw new IllegalArgumentException("Pyrolysis input count must be positive");
        if (inputFluid != null && inputFluid.amount() <= 0) throw new IllegalArgumentException("Pyrolysis input amount must be positive");
        if (outputFluid != null && outputFluid.amount() <= 0) throw new IllegalArgumentException("Pyrolysis output amount must be positive");
        this.id = id;
        this.duration = duration;
        this.inputItem = inputItem;
        this.inputItemCount = inputItemCount;
        this.inputFluid = inputFluid;
        this.outputItem = outputItem == null ? ItemStack.EMPTY : outputItem.copy();
        this.outputFluid = outputFluid;
    }

    public int duration() { return this.duration; }
    public boolean hasInputItem() { return this.inputItem != null; }
    public Ingredient inputItem() { return this.inputItem; }
    public int inputItemCount() { return this.inputItemCount; }
    public boolean hasInputFluid() { return this.inputFluid != null; }
    public FluidAmount inputFluid() { return this.inputFluid; }
    public boolean hasOutputItem() { return !this.outputItem.isEmpty(); }
    public ItemStack outputItem() { return this.outputItem.copy(); }
    public boolean hasOutputFluid() { return this.outputFluid != null; }
    public FluidAmount outputFluid() { return this.outputFluid; }

    /** {@code PyroOvenRecipe.doesRecipeMatch}: the item half; the tank is compared by the machine. */
    public boolean matchesItem(ItemStack stack) {
        if (this.inputItem == null) return stack.isEmpty();
        return !stack.isEmpty() && this.inputItem.test(stack);
    }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.outputItem.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.outputItem.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return PyroCokerRegistration.PYRO_OVEN_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return PyroCokerRegistration.PYRO_OVEN_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<PyroOvenRecipe> {
        @Override public PyroOvenRecipe fromJson(ResourceLocation id, JsonObject json) {
            int duration = GsonHelper.getAsInt(json, "duration");
            Ingredient inputItem = json.has("inputItem") ? Ingredient.fromJson(json.get("inputItem")) : null;
            int inputItemCount = json.has("inputItemCount") ? GsonHelper.getAsInt(json, "inputItemCount") : 1;
            FluidAmount inputFluid = json.has("inputFluid") ? readFluid(json.getAsJsonObject("inputFluid")) : null;
            ItemStack outputItem = json.has("outputItem")
                    ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "outputItem")) : ItemStack.EMPTY;
            FluidAmount outputFluid = json.has("outputFluid") ? readFluid(json.getAsJsonObject("outputFluid")) : null;
            return new PyroOvenRecipe(id, duration, inputItem, inputItemCount, inputFluid, outputItem, outputFluid);
        }

        @Override public PyroOvenRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            int duration = buffer.readVarInt();
            Ingredient inputItem = buffer.readBoolean() ? Ingredient.fromNetwork(buffer) : null;
            int inputItemCount = buffer.readVarInt();
            FluidAmount inputFluid = buffer.readBoolean() ? readFluid(buffer) : null;
            ItemStack outputItem = buffer.readItem();
            FluidAmount outputFluid = buffer.readBoolean() ? readFluid(buffer) : null;
            return new PyroOvenRecipe(id, duration, inputItem, inputItemCount, inputFluid, outputItem, outputFluid);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, PyroOvenRecipe recipe) {
            buffer.writeVarInt(recipe.duration);
            buffer.writeBoolean(recipe.inputItem != null);
            if (recipe.inputItem != null) recipe.inputItem.toNetwork(buffer);
            buffer.writeVarInt(recipe.inputItemCount);
            buffer.writeBoolean(recipe.inputFluid != null);
            if (recipe.inputFluid != null) writeFluid(buffer, recipe.inputFluid);
            buffer.writeItem(recipe.outputItem);
            buffer.writeBoolean(recipe.outputFluid != null);
            if (recipe.outputFluid != null) writeFluid(buffer, recipe.outputFluid);
        }
    }

    /** Reads {@code {"fluid": "HYDROGEN", "amount": 500}}; unknown fluids are rejected. */
    static FluidAmount readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
        int amount = GsonHelper.getAsInt(json, "amount");
        if (amount <= 0) throw new JsonSyntaxException("Fluid amount must be positive");
        return new FluidAmount(fluid, amount);
    }

    static FluidAmount readFluid(FriendlyByteBuf buffer) {
        HbmFluid fluid = HbmFluids.fromName(buffer.readUtf());
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid on the network");
        return new FluidAmount(fluid, buffer.readVarInt());
    }

    static void writeFluid(FriendlyByteBuf buffer, FluidAmount amount) {
        buffer.writeUtf(amount.fluid().getName());
        buffer.writeVarInt(amount.amount());
    }

    /** One fluid and the amount used or produced per operation. */
    public record FluidAmount(HbmFluid fluid, int amount) { }

    @Override public String toString() {
        return "PyroOvenRecipe[" + this.id + ", " + this.duration + "t]";
    }
}
