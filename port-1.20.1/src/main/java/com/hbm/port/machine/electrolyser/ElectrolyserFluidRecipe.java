package com.hbm.port.machine.electrolyser;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.List;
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
 * One {@code hbm:electrolyser_fluid} entry: {@code amount} mB of the input fluid are split into
 * two output fluids during {@code duration} ticks, with optional item by-products.
 *
 * <p>Mirrors {@code ElectrolyserFluidRecipes.ElectrolysisRecipe}. The original registered its
 * defaults in code and loaded {@code hbmElectrolyzerFluid.json} on top; the port keeps only the
 * data-pack form. The serializer reads the original keys ({@code input}, {@code output1},
 * {@code output2}, {@code byproducts}, {@code duration}); unlike the original loader, whose
 * {@code "duraion"} typo made every JSON entry fall back to twenty ticks, the port reads
 * {@code duration} so the water entry can keep the registered ten ticks. Outputs may be
 * {@code NONE} with amount zero, exactly like the original table.</p>
 */
public class ElectrolyserFluidRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final HbmFluid input;
    private final int inputAmount;
    private final FluidOutput output1;
    private final FluidOutput output2;
    private final List<ItemStack> byproducts;
    private final int duration;

    public ElectrolyserFluidRecipe(ResourceLocation id, HbmFluid input, int inputAmount,
            FluidOutput output1, FluidOutput output2, List<ItemStack> byproducts, int duration) {
        if (input == null || input.isNone()) throw new IllegalArgumentException("Electrolyser input fluid is not ported");
        if (inputAmount <= 0) throw new IllegalArgumentException("Electrolyser input amount must be positive");
        if (output1 == null || output2 == null) throw new IllegalArgumentException("Electrolyser needs two outputs");
        if (duration <= 0) throw new IllegalArgumentException("Electrolyser duration must be positive");
        this.id = id;
        this.input = input;
        this.inputAmount = inputAmount;
        this.output1 = output1;
        this.output2 = output2;
        this.byproducts = List.copyOf(byproducts);
        this.duration = duration;
    }

    public HbmFluid input() { return this.input; }
    public int inputAmount() { return this.inputAmount; }
    public FluidOutput output1() { return this.output1; }
    public FluidOutput output2() { return this.output2; }
    public List<ItemStack> byproducts() { return this.byproducts; }
    public int duration() { return this.duration; }

    @Override public boolean matches(Container container, Level level) { return false; }
    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return ItemStack.EMPTY; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return ElectrolyserRegistration.ELECTROLYSER_FLUID_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ElectrolyserRegistration.ELECTROLYSER_FLUID_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<ElectrolyserFluidRecipe> {
        @Override public ElectrolyserFluidRecipe fromJson(ResourceLocation id, JsonObject json) {
            JsonObject inputJson = GsonHelper.getAsJsonObject(json, "input");
            HbmFluid input = readFluid(inputJson, false);
            int amount = GsonHelper.getAsInt(inputJson, "amount");
            FluidOutput output1 = readOutput(GsonHelper.getAsJsonObject(json, "output1"));
            FluidOutput output2 = readOutput(GsonHelper.getAsJsonObject(json, "output2"));

            List<ItemStack> byproducts = new ArrayList<>();
            if (json.has("byproducts")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "byproducts");
                for (int i = 0; i < array.size(); i++) {
                    byproducts.add(ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(array.get(i), "byproducts[" + i + "]")));
                }
            }
            int duration = json.has("duration") ? GsonHelper.getAsInt(json, "duration") : 20;
            return new ElectrolyserFluidRecipe(id, input, amount, output1, output2, byproducts, duration);
        }

        @Override public ElectrolyserFluidRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            HbmFluid input = HbmFluids.fromName(buffer.readUtf());
            int amount = buffer.readVarInt();
            FluidOutput output1 = new FluidOutput(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            FluidOutput output2 = new FluidOutput(HbmFluids.fromName(buffer.readUtf()), buffer.readVarInt());
            int count = buffer.readVarInt();
            List<ItemStack> byproducts = new ArrayList<>(count);
            for (int i = 0; i < count; i++) byproducts.add(buffer.readItem());
            return new ElectrolyserFluidRecipe(id, input, amount, output1, output2, byproducts, buffer.readVarInt());
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ElectrolyserFluidRecipe recipe) {
            buffer.writeUtf(recipe.input.getName());
            buffer.writeVarInt(recipe.inputAmount);
            buffer.writeUtf(recipe.output1.fluid().getName());
            buffer.writeVarInt(recipe.output1.amount());
            buffer.writeUtf(recipe.output2.fluid().getName());
            buffer.writeVarInt(recipe.output2.amount());
            buffer.writeVarInt(recipe.byproducts.size());
            for (ItemStack stack : recipe.byproducts) buffer.writeItem(stack);
            buffer.writeVarInt(recipe.duration);
        }
    }

    /** Resolves {@code {"fluid": "WATER"}}; unknown fluids are rejected unless {@code allowNone}. */
    static HbmFluid readFluid(JsonObject json, boolean allowNone) {
        String name = GsonHelper.getAsString(json, "fluid").toUpperCase(Locale.US);
        HbmFluid fluid = HbmFluids.fromName(name);
        if (fluid.isNone() && !(allowNone && name.equals("NONE"))) {
            throw new JsonSyntaxException("Unknown or unported fluid " + name);
        }
        return fluid;
    }

    static FluidOutput readOutput(JsonObject json) {
        int amount = GsonHelper.getAsInt(json, "amount");
        if (amount < 0) throw new JsonSyntaxException("Electrolyser output amount must not be negative");
        HbmFluid fluid = readFluid(json, true);
        if (fluid.isNone() && amount != 0) throw new JsonSyntaxException("NONE output must have amount 0");
        return new FluidOutput(fluid, amount);
    }

    /** One output tank's fluid and the amount added per operation. */
    public record FluidOutput(HbmFluid fluid, int amount) {
        public FluidOutput {
            if (fluid == null) throw new IllegalArgumentException("Output fluid must not be null");
            if (amount < 0) throw new IllegalArgumentException("Output amount must not be negative");
        }
    }

    @Nullable public static ElectrolyserFluidRecipe find(Level level, HbmFluid type) {
        if (level == null || type == null || type.isNone()) return null;
        for (ElectrolyserFluidRecipe electrolyser : level.getRecipeManager().getAllRecipesFor(ElectrolyserRegistration.ELECTROLYSER_FLUID_TYPE.get())) {
            if (electrolyser.input == type) return electrolyser;
        }
        return null;
    }

    @Override public String toString() {
        return "ElectrolyserFluidRecipe[" + this.id + ", " + this.input + "]";
    }
}
