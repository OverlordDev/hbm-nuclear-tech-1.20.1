package com.hbm.port.machine.oreproc;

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
 * One {@code hbm:crystallizer} entry: an item ingredient plus one acid type are converted into an
 * item output over {@code duration} ticks. Mirrors {@code CrystallizerRecipes.CrystallizerRecipe}:
 * {@code item_amount} is the original {@code setReq} input count and {@code productivity} is the
 * per-effect-upgrade free-output chance.
 */
public class CrystallizerRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient input;
    private final HbmFluid acid;
    private final int acidAmount;
    private final int itemAmount;
    private final int duration;
    private final float productivity;
    private final ItemStack output;

    public CrystallizerRecipe(ResourceLocation id, Ingredient input, HbmFluid acid, int acidAmount,
            int itemAmount, int duration, float productivity, ItemStack output) {
        if (input == null) throw new IllegalArgumentException("Crystallizer input must not be null");
        if (acid == null || acid.isNone()) throw new IllegalArgumentException("Crystallizer acid is not ported");
        if (acidAmount <= 0) throw new IllegalArgumentException("Crystallizer acid amount must be positive");
        if (itemAmount <= 0) throw new IllegalArgumentException("Crystallizer item amount must be positive");
        if (duration <= 0) throw new IllegalArgumentException("Crystallizer duration must be positive");
        if (productivity < 0F) throw new IllegalArgumentException("Crystallizer productivity must not be negative");
        if (output == null || output.isEmpty()) throw new IllegalArgumentException("Crystallizer output must not be empty");
        this.id = id;
        this.input = input;
        this.acid = acid;
        this.acidAmount = acidAmount;
        this.itemAmount = itemAmount;
        this.duration = duration;
        this.productivity = productivity;
        this.output = output.copy();
    }

    public Ingredient input() { return this.input; }
    public HbmFluid acid() { return this.acid; }
    public int acidAmount() { return this.acidAmount; }
    public int itemAmount() { return this.itemAmount; }
    public int duration() { return this.duration; }
    public float productivity() { return this.productivity; }
    public ItemStack output() { return this.output.copy(); }

    @Override public boolean matches(Container container, Level level) {
        return container.getContainerSize() >= 1 && this.input.test(container.getItem(0));
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.output.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, this.input); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return OreProcRegistration.CRYSTALLIZER_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return OreProcRegistration.CRYSTALLIZER_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<CrystallizerRecipe> {
        @Override public CrystallizerRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
            JsonObject fluid = GsonHelper.getAsJsonObject(json, "fluid");
            String name = GsonHelper.getAsString(fluid, "fluid").toUpperCase(Locale.US);
            HbmFluid acid = HbmFluids.fromName(name);
            if (acid.isNone()) throw new JsonSyntaxException("Unknown or unported crystallizer fluid " + name);
            int acidAmount = GsonHelper.getAsInt(fluid, "amount");
            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            int duration = GsonHelper.getAsInt(json, "duration");
            int itemAmount = json.has("item_amount") ? GsonHelper.getAsInt(json, "item_amount") : 1;
            float productivity = json.has("productivity") ? GsonHelper.getAsFloat(json, "productivity") : 0F;
            return new CrystallizerRecipe(id, input, acid, acidAmount, itemAmount, duration, productivity, output);
        }

        @Override public CrystallizerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient input = Ingredient.fromNetwork(buffer);
            HbmFluid acid = HbmFluids.fromName(buffer.readUtf());
            int acidAmount = buffer.readVarInt();
            int itemAmount = buffer.readVarInt();
            int duration = buffer.readVarInt();
            float productivity = buffer.readFloat();
            ItemStack output = buffer.readItem();
            return new CrystallizerRecipe(id, input, acid, acidAmount, itemAmount, duration, productivity, output);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, CrystallizerRecipe recipe) {
            recipe.input.toNetwork(buffer);
            buffer.writeUtf(recipe.acid.getName());
            buffer.writeVarInt(recipe.acidAmount);
            buffer.writeVarInt(recipe.itemAmount);
            buffer.writeVarInt(recipe.duration);
            buffer.writeFloat(recipe.productivity);
            buffer.writeItem(recipe.output);
        }
    }
}
