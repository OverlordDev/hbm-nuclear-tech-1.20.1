package com.hbm.port.machine.mixer;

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
import net.minecraft.world.level.Level;

/**
 * One industrial mixer entry: up to two fluid inputs, one optional solid input, one fluid output,
 * a duration in ticks and no per-tick power field (the machine always draws its own
 * {@code consumption}). Port of {@code MixerRecipes.MixerRecipe}, whose constructor is
 * {@code (output, processTime)} with the optional {@code setStack1}, {@code setStack2} and
 * {@code setSolid} parts.
 *
 * <p>Matching is by output fluid, never by container, so {@link #matches} is false and
 * {@link MixerRecipes#forOutput} scans the loaded recipes for a given tank type. The original
 * keeps an array per output type and indexes it with the machine's {@code recipeIndex}; the port
 * sorts the matching recipes by id, which reproduces the deterministic array order for the one
 * ported entry.</p>
 */
public class MixerRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    @Nullable private final FluidStack input1;
    @Nullable private final FluidStack input2;
    @Nullable private final Ingredient solidInput;
    private final int solidCount;
    private final HbmFluid outputFluid;
    private final int outputAmount;
    private final int duration;

    public MixerRecipe(ResourceLocation id, @Nullable FluidStack input1, @Nullable FluidStack input2,
                       @Nullable Ingredient solidInput, int solidCount, HbmFluid outputFluid, int outputAmount, int duration) {
        if (outputFluid == null || outputFluid.isNone()) throw new IllegalArgumentException("Mixer recipe output fluid is not ported");
        if (outputAmount < 1) throw new IllegalArgumentException("Mixer recipe output amount must be positive");
        if (duration < 1) throw new IllegalArgumentException("Mixer recipe duration must be positive");
        if (input1 == null && input2 == null && solidInput == null) throw new IllegalArgumentException("Mixer recipe has no inputs");
        if (input1 != null && input1.amount() < 1) throw new IllegalArgumentException("Mixer recipe input1 amount must be positive");
        if (input2 != null && input2.amount() < 1) throw new IllegalArgumentException("Mixer recipe input2 amount must be positive");
        if (solidInput != null && (solidCount < 1 || solidCount > 64)) throw new IllegalArgumentException("Mixer recipe solid count must be 1..64");
        if (solidInput == null && solidCount != 0) throw new IllegalArgumentException("Mixer recipe has a solid count without a solid input");
        this.id = id;
        this.input1 = input1;
        this.input2 = input2;
        this.solidInput = solidInput;
        this.solidCount = solidCount;
        this.outputFluid = outputFluid;
        this.outputAmount = outputAmount;
        this.duration = duration;
    }

    @Nullable public FluidStack input1() { return this.input1; }
    @Nullable public FluidStack input2() { return this.input2; }
    @Nullable public Ingredient solidInput() { return this.solidInput; }
    public int solidCount() { return this.solidCount; }
    public HbmFluid outputFluid() { return this.outputFluid; }
    public int outputAmount() { return this.outputAmount; }
    public int duration() { return this.duration; }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }

    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        if (this.solidInput != null) ingredients.add(this.solidInput);
        return ingredients;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return MixerRegistration.MIXER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return MixerRegistration.MIXER_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<MixerRecipe> {
        @Override public MixerRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject output = GsonHelper.getAsJsonObject(json, "output");
            HbmFluid outputFluid = readFluid(output);
            int outputAmount = GsonHelper.getAsInt(output, "amount");
            int duration = GsonHelper.getAsInt(json, "duration");
            FluidStack input1 = json.has("input1") ? readStack(GsonHelper.getAsJsonObject(json, "input1")) : null;
            FluidStack input2 = json.has("input2") ? readStack(GsonHelper.getAsJsonObject(json, "input2")) : null;
            Ingredient solid = null;
            int solidCount = 0;
            if (json.has("solid")) {
                solid = Ingredient.fromJson(json.get("solid"));
                if (solid.isEmpty()) throw new JsonSyntaxException("Mixer recipe solid input is empty");
                solidCount = GsonHelper.getAsInt(json, "solid_count", 1);
            }
            return new MixerRecipe(id, input1, input2, solid, solidCount, outputFluid, outputAmount, duration);
        }

        @Override public MixerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            FluidStack input1 = buffer.readBoolean() ? readStack(buffer) : null;
            FluidStack input2 = buffer.readBoolean() ? readStack(buffer) : null;
            Ingredient solid = buffer.readBoolean() ? Ingredient.fromNetwork(buffer) : null;
            int solidCount = solid == null ? 0 : buffer.readVarInt();
            HbmFluid outputFluid = HbmFluids.fromName(buffer.readUtf());
            int outputAmount = buffer.readVarInt();
            int duration = buffer.readVarInt();
            return new MixerRecipe(id, input1, input2, solid, solidCount, outputFluid, outputAmount, duration);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, MixerRecipe recipe) {
            writeStack(buffer, recipe.input1);
            writeStack(buffer, recipe.input2);
            buffer.writeBoolean(recipe.solidInput != null);
            if (recipe.solidInput != null) {
                recipe.solidInput.toNetwork(buffer);
                buffer.writeVarInt(recipe.solidCount);
            }
            buffer.writeUtf(recipe.outputFluid.getName());
            buffer.writeVarInt(recipe.outputAmount);
            buffer.writeVarInt(recipe.duration);
        }

        private static void writeStack(FriendlyByteBuf buffer, @Nullable FluidStack stack) {
            buffer.writeBoolean(stack != null);
            if (stack != null) {
                buffer.writeUtf(stack.fluid().getName());
                buffer.writeVarInt(stack.amount());
            }
        }

        private static FluidStack readStack(FriendlyByteBuf buffer) {
            return new FluidStack(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
        }

        private static FluidStack readStack(JsonObject json) {
            int amount = GsonHelper.getAsInt(json, "amount");
            if (amount < 1) throw new JsonSyntaxException("Mixer recipe fluid amount must be positive");
            return new FluidStack(readFluid(json), amount);
        }
    }

    /** Resolves {@code {"fluid": "WATER"}}; unknown fluids are rejected. */
    static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
        return fluid;
    }

    /** One fluid input or output: the internal type and the amount in mB. */
    public record FluidStack(HbmFluid fluid, int amount) { }

    @Override public String toString() {
        return "MixerRecipe[" + this.id + ", " + this.outputFluid + " x" + this.outputAmount + "]";
    }
}
