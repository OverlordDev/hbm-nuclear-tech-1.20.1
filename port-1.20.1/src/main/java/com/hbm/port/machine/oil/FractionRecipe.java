package com.hbm.port.machine.oil;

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
import net.minecraft.world.level.Level;

/**
 * One fractioning entry: a fluid in, two fractions out. Port of the
 * {@code Map<FluidType, Pair<FluidStack, FluidStack>>} values of
 * {@code com.hbm.inventory.recipes.FractionRecipes}.
 *
 * <p>The original consumes a fixed 100 mB per operation and stores no duration or item inputs, so
 * the recipe has no input amount field; matching is by tank fluid, never by a container. The
 * ten-tick operation interval lives on {@link FractionTowerEntity}.</p>
 */
public class FractionRecipe implements Recipe<Container> {
    /** The original always consumes 100 mB, independent of the recipe. */
    public static final int INPUT_AMOUNT = 100;

    private final ResourceLocation id;
    private final HbmFluid input;
    private final Fraction output1;
    private final Fraction output2;

    public FractionRecipe(ResourceLocation id, HbmFluid input, Fraction output1, Fraction output2) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Fraction recipe input fluid is not ported");
        if (output1 == null || output1.fluid() == null || output1.fluid().isNone()) {
            throw new IllegalArgumentException("Fraction recipe output 1 is not ported");
        }
        if (output2 == null || output2.fluid() == null || output2.fluid().isNone()) {
            throw new IllegalArgumentException("Fraction recipe output 2 is not ported");
        }
        if (output1.amount() < 0 || output2.amount() < 0) {
            throw new IllegalArgumentException("Fraction recipe output amount must not be negative");
        }
        this.id = id;
        this.input = input;
        this.output1 = output1;
        this.output2 = output2;
    }

    public HbmFluid input() { return this.input; }
    public int inputAmount() { return INPUT_AMOUNT; }
    public Fraction output1() { return this.output1; }
    public Fraction output2() { return this.output2; }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return FractionRegistration.FRACTION_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return FractionRegistration.FRACTION_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<FractionRecipe> {
        @Override public FractionRecipe fromJson(ResourceLocation id, JsonObject json) {
            HbmFluid input = readFluid(GsonHelper.getAsJsonObject(json, "input"));
            Fraction output1 = readFraction(GsonHelper.getAsJsonObject(json, "output1"));
            Fraction output2 = readFraction(GsonHelper.getAsJsonObject(json, "output2"));
            return new FractionRecipe(id, input, output1, output2);
        }

        @Override public FractionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            HbmFluid input = HbmFluids.fromName(buffer.readUtf());
            Fraction output1 = new Fraction(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            Fraction output2 = new Fraction(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            return new FractionRecipe(id, input, output1, output2);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, FractionRecipe recipe) {
            buffer.writeUtf(recipe.input.getName());
            buffer.writeUtf(recipe.output1.fluid().getName());
            buffer.writeVarInt(recipe.output1.amount());
            buffer.writeUtf(recipe.output2.fluid().getName());
            buffer.writeVarInt(recipe.output2.amount());
        }

        private static Fraction readFraction(JsonObject json) {
            int amount = GsonHelper.getAsInt(json, "amount");
            if (amount < 0) throw new JsonSyntaxException("Fraction recipe output amount must not be negative");
            return new Fraction(readFluid(json), amount);
        }

        /** Resolves {@code {"fluid": "BITUMEN"}}; unknown or unported fluids are rejected. */
        private static HbmFluid readFluid(JsonObject json) {
            String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
            HbmFluid fluid = HbmFluids.fromName(name);
            if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
            return fluid;
        }
    }

    /** One output tank's fluid and the amount added per operation. */
    public record Fraction(HbmFluid fluid, int amount) { }

    @Override public String toString() {
        return "FractionRecipe[" + this.id + ", " + this.input + "]";
    }
}
