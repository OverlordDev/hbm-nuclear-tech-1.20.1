package com.hbm.port.machine.oreproc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.ArrayList;
import java.util.List;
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
 * One {@code hbm:arc_furnace} entry: an item ingredient is converted either into a solid item
 * ({@code solid}) or into a bath of molten material ({@code fluid}), mirroring
 * {@code ArcFurnaceRecipes.ArcFurnaceRecipe}. The machine consumes the same input in both modes,
 * but only recipes carrying the output for the selected mode match.
 */
public class ArcFurnaceRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient input;
    private final ItemStack solidOutput;
    private final List<MoltenStack> fluidOutput;

    public ArcFurnaceRecipe(ResourceLocation id, Ingredient input, ItemStack solidOutput, List<MoltenStack> fluidOutput) {
        if (input == null) throw new IllegalArgumentException("Arc furnace input must not be null");
        if (solidOutput == null || fluidOutput == null) throw new IllegalArgumentException("Arc furnace outputs must not be null");
        if (solidOutput.isEmpty() && fluidOutput.isEmpty()) throw new IllegalArgumentException("Arc furnace recipe needs an output");
        this.id = id;
        this.input = input;
        this.solidOutput = solidOutput.copy();
        this.fluidOutput = List.copyOf(fluidOutput);
    }

    public Ingredient input() { return this.input; }
    public ItemStack solidOutput() { return this.solidOutput.copy(); }
    public List<MoltenStack> fluidOutput() { return this.fluidOutput.stream().map(MoltenStack::copy).toList(); }
    public boolean hasSolid() { return !this.solidOutput.isEmpty(); }
    public boolean hasLiquid() { return !this.fluidOutput.isEmpty(); }

    @Override public boolean matches(Container container, Level level) {
        return container.getContainerSize() >= 1 && this.input.test(container.getItem(0));
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.solidOutput.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.solidOutput.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, this.input); }
    @Override public boolean isSpecial() { return true; }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return OreProcRegistration.ARC_FURNACE_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return OreProcRegistration.ARC_FURNACE_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<ArcFurnaceRecipe> {
        @Override public ArcFurnaceRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient input = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "input"));
            ItemStack solid = json.has("solid") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "solid")) : ItemStack.EMPTY;

            List<MoltenStack> fluids = new ArrayList<>();
            if (json.has("fluid")) {
                JsonArray array = GsonHelper.getAsJsonArray(json, "fluid");
                for (JsonElement element : array) {
                    JsonObject entry = GsonHelper.convertToJsonObject(element, "fluid");
                    MoltenMaterial material = readMaterial(entry);
                    int amount = GsonHelper.getAsInt(entry, "amount");
                    if (amount <= 0) throw new JsonSyntaxException("Arc furnace fluid amount must be positive");
                    fluids.add(new MoltenStack(material, amount));
                }
            }
            return new ArcFurnaceRecipe(id, input, solid, fluids);
        }

        private static MoltenMaterial readMaterial(JsonObject entry) {
            if (entry.has("material_id")) {
                MoltenMaterial material = MoltenMaterials.byId(GsonHelper.getAsInt(entry, "material_id"));
                if (material == null) throw new JsonSyntaxException("Unknown arc furnace material id");
                return material;
            }
            String name = GsonHelper.getAsString(entry, "material");
            MoltenMaterial material = MoltenMaterials.byName(name);
            if (material == null) {
                String capitalised = name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
                material = MoltenMaterials.byName(capitalised);
            }
            if (material == null) throw new JsonSyntaxException("Unknown or unported arc furnace material " + name);
            return material;
        }

        @Override public ArcFurnaceRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient input = Ingredient.fromNetwork(buffer);
            ItemStack solid = buffer.readItem();
            int count = buffer.readVarInt();
            List<MoltenStack> fluids = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                MoltenMaterial material = MoltenMaterials.byId(buffer.readVarInt());
                if (material == null) throw new IllegalArgumentException("Unknown arc furnace material id on the network");
                fluids.add(new MoltenStack(material, buffer.readVarInt()));
            }
            return new ArcFurnaceRecipe(id, input, solid, fluids);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, ArcFurnaceRecipe recipe) {
            recipe.input.toNetwork(buffer);
            buffer.writeItem(recipe.solidOutput);
            buffer.writeVarInt(recipe.fluidOutput.size());
            for (MoltenStack stack : recipe.fluidOutput) {
                buffer.writeVarInt(stack.material.id());
                buffer.writeVarInt(stack.amount);
            }
        }
    }
}
