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
 * One liquefaction entry: one item in, one fluid amount out. Port of the
 * {@code HashMap<Object, FluidStack>} of {@code LiquefactionRecipes}.
 *
 * <p>The original keys were {@code ComparableStack}/ore dictionary strings and the input count was
 * ignored (one item is consumed); the port uses a normal {@link Ingredient}, which also ignores the
 * stack size, so a stack of any size matches and one item is consumed per operation. There is no
 * chance-based output in the original and none here.</p>
 */
public class LiquefactionRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient input;
    private final HbmFluid fluid;
    private final int amount;

    public LiquefactionRecipe(ResourceLocation id, Ingredient input, HbmFluid fluid, int amount) {
        if (input.isEmpty()) throw new IllegalArgumentException("Liquefaction recipe input is empty");
        if (fluid == null || fluid.isNone()) throw new IllegalArgumentException("Liquefaction recipe output fluid is not ported");
        if (amount < 1) throw new IllegalArgumentException("Liquefaction recipe amount must be positive");
        this.id = id;
        this.input = input;
        this.fluid = fluid;
        this.amount = amount;
    }

    public Ingredient input() { return this.input; }
    public HbmFluid fluid() { return this.fluid; }
    public int amount() { return this.amount; }

    @Override public boolean matches(Container container, Level level) {
        return container.getContainerSize() >= 1 && this.input.test(container.getItem(0));
    }

    /** Fluid recipes have no item result; {@link #fluid()} and {@link #amount()} carry the output. */
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, this.input); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return LiquefactorRegistration.LIQUEFACTOR_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return LiquefactorRegistration.LIQUEFACTOR_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<LiquefactionRecipe> {
        @Override public LiquefactionRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
            JsonObject output = GsonHelper.getAsJsonObject(json, "output");
            HbmFluid fluid = readFluid(output);
            int amount = GsonHelper.getAsInt(output, "amount");
            if (amount < 1) throw new JsonSyntaxException("Liquefaction recipe amount must be positive");
            return new LiquefactionRecipe(id, input, fluid, amount);
        }

        @Override public LiquefactionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient input = Ingredient.fromNetwork(buffer);
            HbmFluid fluid = HbmFluids.fromName(buffer.readUtf());
            return new LiquefactionRecipe(id, input, fluid, buffer.readVarInt());
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, LiquefactionRecipe recipe) {
            recipe.input.toNetwork(buffer);
            buffer.writeUtf(recipe.fluid.getName());
            buffer.writeVarInt(recipe.amount);
        }
    }

    /** Resolves {@code {"fluid": "WATER", "amount": 500}}; unknown fluids are rejected. */
    static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
        return fluid;
    }

    @Override public String toString() {
        return "LiquefactionRecipe[" + this.id + ", " + this.fluid + " x" + this.amount + "]";
    }
}
