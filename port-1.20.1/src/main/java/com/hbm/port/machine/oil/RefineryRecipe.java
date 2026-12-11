package com.hbm.port.machine.oil;

import com.google.gson.JsonArray;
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
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * One refinery entry: a hot crude fluid in, four fractions out, one optional solid by-product.
 * Port of {@code RefineryRecipes.RefineryRecipe}, whose {@code FluidStack[] outputs} always holds
 * exactly four entries.
 *
 * <p>The original consumes 100 mB per operation and cannot be configured otherwise ("Inputs always
 * assume 100mB, input ammount cannot be changed"), so the input object carries no amount. Matching
 * is by fluid, never by container, so {@link #matches} is false and
 * {@link RefineryRecipes#find(Level, HbmFluid)} scans the loaded recipes instead.</p>
 */
public class RefineryRecipe implements Recipe<Container> {
    /** {@code 100} mB of input consumed per operation. */
    public static final int INPUT_AMOUNT = 100;
    public static final int OUTPUT_COUNT = 4;

    private final ResourceLocation id;
    private final HbmFluid input;
    private final Fraction[] outputs;
    private final ItemStack solid;

    public RefineryRecipe(ResourceLocation id, HbmFluid input, Fraction[] outputs, ItemStack solid) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Refinery recipe input fluid is not ported");
        if (outputs == null || outputs.length != OUTPUT_COUNT) throw new IllegalArgumentException("Refinery recipe needs exactly four outputs");
        for (Fraction fraction : outputs) {
            if (fraction == null || fraction.fluid() == null || fraction.fluid().isNone()) {
                throw new IllegalArgumentException("Refinery recipe output fluid is not ported");
            }
            if (fraction.amount() < 0) throw new IllegalArgumentException("Refinery recipe output amount must not be negative");
        }
        this.id = id;
        this.input = input;
        this.outputs = outputs.clone();
        this.solid = solid == null ? ItemStack.EMPTY : solid.copy();
    }

    public HbmFluid input() { return this.input; }
    public int inputAmount() { return INPUT_AMOUNT; }
    public Fraction output(int index) { return this.outputs[index]; }
    public Fraction[] outputs() { return this.outputs.clone(); }
    public ItemStack solid() { return this.solid.copy(); }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.solid.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return RefineryRegistration.REFINERY_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return RefineryRegistration.REFINERY_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<RefineryRecipe> {
        @Override public RefineryRecipe fromJson(ResourceLocation id, JsonObject json) {
            HbmFluid input = readFluid(GsonHelper.getAsJsonObject(json, "input"));
            JsonArray array = GsonHelper.getAsJsonArray(json, "outputs");
            if (array.size() != OUTPUT_COUNT) throw new JsonSyntaxException("Refinery recipe needs exactly four outputs");
            Fraction[] outputs = new Fraction[OUTPUT_COUNT];
            for (int i = 0; i < OUTPUT_COUNT; i++) {
                JsonObject entry = GsonHelper.convertToJsonObject(array.get(i), "outputs[" + i + "]");
                int amount = GsonHelper.getAsInt(entry, "amount");
                if (amount < 0) throw new JsonSyntaxException("Refinery recipe output amount must not be negative");
                outputs[i] = new Fraction(readFluid(entry), amount);
            }
            ItemStack solid = json.has("solid")
                    ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "solid"))
                    : ItemStack.EMPTY;
            return new RefineryRecipe(id, input, outputs, solid);
        }

        @Override public RefineryRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            HbmFluid input = HbmFluids.fromName(buffer.readUtf());
            Fraction[] outputs = new Fraction[OUTPUT_COUNT];
            for (int i = 0; i < OUTPUT_COUNT; i++) {
                outputs[i] = new Fraction(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            }
            return new RefineryRecipe(id, input, outputs, buffer.readItem());
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, RefineryRecipe recipe) {
            buffer.writeUtf(recipe.input.getName());
            for (Fraction fraction : recipe.outputs) {
                buffer.writeUtf(fraction.fluid().getName());
                buffer.writeVarInt(fraction.amount());
            }
            buffer.writeItem(recipe.solid);
        }
    }

    /** Resolves {@code {"fluid": "HOTOIL"}}; unknown fluids are rejected. */
    static HbmFluid readFluid(JsonObject json) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone()) throw new JsonSyntaxException("Unknown or unported fluid " + name);
        return fluid;
    }

    /** One output tank's fluid and the amount added per operation. */
    public record Fraction(HbmFluid fluid, int amount) { }

    @Override public String toString() {
        return "RefineryRecipe[" + this.id + ", " + this.input + "]";
    }
}
