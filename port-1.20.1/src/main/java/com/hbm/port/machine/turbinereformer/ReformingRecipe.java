package com.hbm.port.machine.turbinereformer;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Locale;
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

/**
 * One reforming entry: one fluid in, three fluids out. Port of the
 * {@code Map<FluidType, Triplet<FluidStack, FluidStack, FluidStack>>} values of
 * {@code com.hbm.inventory.recipes.ReformingRecipes}.
 *
 * <p>The original always consumes 100 mB of the input and 20,000 HE per operation, so neither
 * amount is stored in the recipe; the three outputs' own amounts are what the reformer adds.
 * Reforming is a single-step conversion, so unlike the cracking tower there is no second input
 * fluid.</p>
 */
public class ReformingRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final HbmFluid input;
    private final Output output1;
    private final Output output2;
    private final Output output3;

    public ReformingRecipe(ResourceLocation id, HbmFluid input, Output output1, Output output2, Output output3) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Reforming recipe input fluid is not ported");
        this.id = id;
        this.input = input;
        this.output1 = require(output1, 1);
        this.output2 = require(output2, 2);
        this.output3 = require(output3, 3);
    }

    private static Output require(Output output, int index) {
        if (output == null || output.fluid() == null || output.fluid().isNone()) {
            throw new IllegalArgumentException("Reforming recipe output " + index + " is not ported");
        }
        if (output.amount() <= 0) throw new IllegalArgumentException("Reforming recipe output " + index + " amount must be positive");
        return output;
    }

    public HbmFluid input() { return this.input; }
    public Output output1() { return this.output1; }
    public Output output2() { return this.output2; }
    public Output output3() { return this.output3; }

    @Override public boolean matches(Container container, net.minecraft.world.level.Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return TurbineReformerRegistration.REFORMING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return TurbineReformerRegistration.REFORMING_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<ReformingRecipe> {
        @Override public ReformingRecipe fromJson(ResourceLocation id, JsonObject json) {
            HbmFluid input = readFluid(GsonHelper.getAsJsonObject(json, "input"));
            Output output1 = readOutput(GsonHelper.getAsJsonObject(json, "output1"));
            Output output2 = readOutput(GsonHelper.getAsJsonObject(json, "output2"));
            Output output3 = readOutput(GsonHelper.getAsJsonObject(json, "output3"));
            return new ReformingRecipe(id, input, output1, output2, output3);
        }

        @Override public ReformingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            HbmFluid input = HbmFluids.fromName(buffer.readUtf());
            Output output1 = new Output(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            Output output2 = new Output(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            Output output3 = new Output(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            return new ReformingRecipe(id, input, output1, output2, output3);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ReformingRecipe recipe) {
            buffer.writeUtf(recipe.input.getName());
            buffer.writeUtf(recipe.output1.fluid().getName());
            buffer.writeVarInt(recipe.output1.amount());
            buffer.writeUtf(recipe.output2.fluid().getName());
            buffer.writeVarInt(recipe.output2.amount());
            buffer.writeUtf(recipe.output3.fluid().getName());
            buffer.writeVarInt(recipe.output3.amount());
        }

        private static Output readOutput(JsonObject json) {
            HbmFluid fluid = readFluid(json);
            int amount = GsonHelper.getAsInt(json, "amount");
            if (fluid.isNone()) throw new JsonSyntaxException("Reforming recipe outputs must be ported fluids");
            if (amount <= 0) throw new JsonSyntaxException("Reforming recipe output amount must be positive");
            return new Output(fluid, amount);
        }

        /** Resolves {@code {"fluid": "NAPHTHA"}}; unknown or unported fluids are rejected. */
        private static HbmFluid readFluid(JsonObject json) {
            String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
            HbmFluid fluid = HbmFluids.fromName(name);
            if (fluid.isNone() && !name.equals("NONE")) throw new JsonSyntaxException("Unknown or unported fluid " + name);
            return fluid;
        }
    }

    /** One output tank's fluid and the amount added per operation. */
    public record Output(HbmFluid fluid, int amount) { }

    @Override public String toString() {
        return "ReformingRecipe[" + this.id + ", " + this.input + "]";
    }
}
