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
 * One cracking entry: a fluid in, two fluids out. Port of the
 * {@code Map<FluidType, Pair<FluidStack, FluidStack>>} values of
 * {@code com.hbm.inventory.recipes.CrackingRecipes}.
 *
 * <p>The original always consumes 100 mB of the input plus 200 mB of steam and produces 2 mB of
 * spent steam per operation, so none of those amounts are stored in the recipe; the pair's own
 * amounts are the two outputs. The second output may be {@link HbmFluids#NONE} with amount 0,
 * exactly like the original {@code KEROSENE} entry {@code PETROLEUM 60 + NONE 0}. The five-tick
 * operation interval and the fixed steam amounts live on {@link CrackerEntity}.</p>
 */
public class CrackingRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final HbmFluid input;
    private final Output output1;
    private final Output output2;

    public CrackingRecipe(ResourceLocation id, HbmFluid input, Output output1, Output output2) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Cracking recipe input fluid is not ported");
        if (output1 == null || output1.fluid() == null || output1.fluid().isNone()) {
            throw new IllegalArgumentException("Cracking recipe output 1 is not ported");
        }
        if (output1.amount() <= 0) throw new IllegalArgumentException("Cracking recipe output 1 amount must be positive");
        if (output2 == null || output2.fluid() == null) throw new IllegalArgumentException("Cracking recipe output 2 is missing");
        if (output2.fluid().isNone() ? output2.amount() != 0 : output2.amount() <= 0) {
            throw new IllegalArgumentException("Cracking recipe output 2 must be a ported fluid, or NONE with amount 0");
        }
        this.id = id;
        this.input = input;
        this.output1 = output1;
        this.output2 = output2;
    }

    public HbmFluid input() { return this.input; }
    public Output output1() { return this.output1; }
    public Output output2() { return this.output2; }
    public boolean hasSecondOutput() { return !this.output2.fluid().isNone(); }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return CrackerRegistration.CRACKING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return CrackerRegistration.CRACKING_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<CrackingRecipe> {
        @Override public CrackingRecipe fromJson(ResourceLocation id, JsonObject json) {
            HbmFluid input = readFluid(GsonHelper.getAsJsonObject(json, "input"));
            Output output1 = readOutput(GsonHelper.getAsJsonObject(json, "output1"), false);
            Output output2 = readOutput(GsonHelper.getAsJsonObject(json, "output2"), true);
            return new CrackingRecipe(id, input, output1, output2);
        }

        @Override public CrackingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            HbmFluid input = HbmFluids.fromName(buffer.readUtf());
            Output output1 = new Output(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            Output output2 = new Output(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            return new CrackingRecipe(id, input, output1, output2);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, CrackingRecipe recipe) {
            buffer.writeUtf(recipe.input.getName());
            buffer.writeUtf(recipe.output1.fluid().getName());
            buffer.writeVarInt(recipe.output1.amount());
            buffer.writeUtf(recipe.output2.fluid().getName());
            buffer.writeVarInt(recipe.output2.amount());
        }

        /** Only the second output may be {@code NONE}, and then only with amount 0. */
        private static Output readOutput(JsonObject json, boolean allowNone) {
            HbmFluid fluid = readFluid(json);
            int amount = GsonHelper.getAsInt(json, "amount");
            if (allowNone && fluid.isNone()) {
                if (amount != 0) throw new JsonSyntaxException("A NONE cracking output must have amount 0");
                return new Output(fluid, 0);
            }
            if (fluid.isNone()) throw new JsonSyntaxException("Cracking recipe output 1 must be a ported fluid");
            if (amount <= 0) throw new JsonSyntaxException("Cracking recipe output amount must be positive");
            return new Output(fluid, amount);
        }

        /** Resolves {@code {"fluid": "BITUMEN"}}; unknown or unported fluids are rejected. */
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
        return "CrackingRecipe[" + this.id + ", " + this.input + "]";
    }
}
