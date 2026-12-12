package com.hbm.port.machine.workshop;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.List;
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
 * One {@code hbm:soldering} entry, the port of
 * {@code SolderingRecipes.SolderingRecipe}.
 *
 * <p>The original recipe has three separate ingredient groups - three topping slots, two PCB
 * slots and one solder slot - plus an optional fluid, an output, a {@code duration} in ticks and a
 * {@code consumption} in HE per tick. {@link #matchesGroup} reproduces
 * {@code SerializableRecipe.matchesIngredients}: every non-empty input of the group must match one
 * still-unused ingredient and carry at least its count, every ingredient must be used, and extra
 * inputs reject the recipe.</p>
 */
public class SolderingRecipe implements Recipe<Container> {
    public static final int TOPPING_SLOTS = 3;
    public static final int PCB_SLOTS = 2;
    public static final int SOLDER_SLOTS = 1;

    private final ResourceLocation id;
    private final List<WorkshopIngredient> toppings;
    private final List<WorkshopIngredient> pcb;
    private final List<WorkshopIngredient> solder;
    @Nullable private final HbmFluid fluid;
    private final int fluidAmount;
    private final ItemStack output;
    private final int duration;
    private final long consumption;

    public SolderingRecipe(ResourceLocation id, List<WorkshopIngredient> toppings, List<WorkshopIngredient> pcb,
            List<WorkshopIngredient> solder, @Nullable HbmFluid fluid, int fluidAmount, ItemStack output,
            int duration, long consumption) {
        if (output.isEmpty()) throw new IllegalArgumentException("Soldering recipe needs an output");
        if (duration <= 0) throw new IllegalArgumentException("Soldering duration must be positive");
        if (consumption < 0) throw new IllegalArgumentException("Soldering consumption must not be negative");
        if (fluid != null && fluid.isNone()) throw new IllegalArgumentException("Soldering fluid must be ported");
        if (fluid == null && fluidAmount != 0) throw new IllegalArgumentException("Soldering fluid amount without a fluid");
        if (fluid != null && fluidAmount <= 0) throw new IllegalArgumentException("Soldering fluid amount must be positive");
        this.id = id;
        this.toppings = List.copyOf(toppings);
        this.pcb = List.copyOf(pcb);
        this.solder = List.copyOf(solder);
        this.fluid = fluid;
        this.fluidAmount = fluidAmount;
        this.output = output.copy();
        this.duration = duration;
        this.consumption = consumption;
    }

    public List<WorkshopIngredient> toppings() { return this.toppings; }
    public List<WorkshopIngredient> pcb() { return this.pcb; }
    public List<WorkshopIngredient> solder() { return this.solder; }
    @Nullable public HbmFluid fluid() { return this.fluid; }
    public int fluidAmount() { return this.fluidAmount; }
    public ItemStack output() { return this.output.copy(); }
    public int duration() { return this.duration; }
    public long consumption() { return this.consumption; }

    /** {@code SolderingRecipes.getRecipe}; the six machine slots in their three groups. */
    public boolean matches(ItemStack[] toppings, ItemStack[] pcb, ItemStack[] solder) {
        return matchesGroup(this.toppings, toppings) && matchesGroup(this.pcb, pcb) && matchesGroup(this.solder, solder);
    }

    /**
     * {@code SerializableRecipe.matchesIngredients}: inputs are consumed in order, every recipe
     * ingredient must be matched exactly once and no extra non-empty input may remain.
     */
    public static boolean matchesGroup(List<WorkshopIngredient> ingredients, ItemStack[] inputs) {
        List<WorkshopIngredient> remaining = new ArrayList<>(ingredients);
        for (ItemStack input : inputs) {
            if (input == null || input.isEmpty()) continue;
            boolean matched = false;
            var iterator = remaining.iterator();
            while (iterator.hasNext()) {
                if (iterator.next().test(input)) {
                    iterator.remove();
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }
        return remaining.isEmpty();
    }

    /** {@code consumeItems}: each ingredient is taken from the first slot of its group that holds enough. */
    public void consume(Container container) {
        consumeGroup(this.toppings, container, 0, TOPPING_SLOTS);
        consumeGroup(this.pcb, container, TOPPING_SLOTS, TOPPING_SLOTS + PCB_SLOTS);
        consumeGroup(this.solder, container, TOPPING_SLOTS + PCB_SLOTS, TOPPING_SLOTS + PCB_SLOTS + SOLDER_SLOTS);
    }

    private static void consumeGroup(List<WorkshopIngredient> ingredients, Container container, int firstSlot, int lastSlotExclusive) {
        for (WorkshopIngredient ingredient : ingredients) {
            for (int i = firstSlot; i < lastSlotExclusive; i++) {
                if (i >= container.getContainerSize()) break;
                if (ingredient.test(container.getItem(i))) {
                    container.removeItem(i, ingredient.count());
                    break;
                }
            }
        }
    }

    @Override public boolean matches(Container container, Level level) {
        ItemStack[] toppingStacks = new ItemStack[TOPPING_SLOTS];
        for (int i = 0; i < TOPPING_SLOTS; i++) toppingStacks[i] = container.getItem(i);
        ItemStack[] pcbStacks = new ItemStack[PCB_SLOTS];
        for (int i = 0; i < PCB_SLOTS; i++) pcbStacks[i] = container.getItem(TOPPING_SLOTS + i);
        ItemStack[] solderStacks = {container.getItem(TOPPING_SLOTS + PCB_SLOTS)};
        return this.matches(toppingStacks, pcbStacks, solderStacks);
    }

    @Override public ItemStack assemble(Container container, RegistryAccess registry) { return this.output.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registry) { return this.output.copy(); }
    @Override public ResourceLocation getId() { return this.id; }
    @Override public RecipeSerializer<?> getSerializer() { return WorkshopRegistration.SOLDERING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return WorkshopRegistration.SOLDERING_TYPE.get(); }

    /** All three ingredient groups in the original key order, for recipe viewers. */
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (WorkshopIngredient ingredient : this.toppings) list.add(ingredient.ingredient());
        for (WorkshopIngredient ingredient : this.pcb) list.add(ingredient.ingredient());
        for (WorkshopIngredient ingredient : this.solder) list.add(ingredient.ingredient());
        return list;
    }

    public static class Serializer implements RecipeSerializer<SolderingRecipe> {
        @Override public SolderingRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<WorkshopIngredient> toppings = readGroup(json, "toppings");
            List<WorkshopIngredient> pcb = readGroup(json, "pcb");
            List<WorkshopIngredient> solder = readGroup(json, "solder");

            HbmFluid fluid = null;
            int fluidAmount = 0;
            if (json.has("fluid")) {
                JsonObject fluidJson = GsonHelper.getAsJsonObject(json, "fluid");
                fluid = WorkshopIngredient.readFluid(fluidJson);
                fluidAmount = GsonHelper.getAsInt(fluidJson, "amount");
            }

            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            int duration = GsonHelper.getAsInt(json, "duration");
            long consumption = GsonHelper.getAsLong(json, "consumption");
            return new SolderingRecipe(id, toppings, pcb, solder, fluid, fluidAmount, output, duration, consumption);
        }

        private static List<WorkshopIngredient> readGroup(JsonObject json, String key) {
            JsonArray array = GsonHelper.getAsJsonArray(json, key);
            List<WorkshopIngredient> ingredients = new ArrayList<>(array.size());
            for (int i = 0; i < array.size(); i++) {
                JsonObject inputJson = GsonHelper.convertToJsonObject(array.get(i), key + "[" + i + "]");
                JsonObject ingredientJson = GsonHelper.getAsJsonObject(inputJson, "ingredient");
                int count = GsonHelper.getAsInt(inputJson, "count", 1);
                ingredients.add(new WorkshopIngredient(WorkshopIngredient.readIngredient(ingredientJson), count));
            }
            return ingredients;
        }

        @Override public SolderingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            List<WorkshopIngredient> toppings = readGroup(buffer);
            List<WorkshopIngredient> pcb = readGroup(buffer);
            List<WorkshopIngredient> solder = readGroup(buffer);
            HbmFluid fluid = buffer.readBoolean() ? HbmFluids.fromName(buffer.readUtf()) : null;
            int fluidAmount = fluid == null ? 0 : buffer.readVarInt();
            ItemStack output = buffer.readItem();
            int duration = buffer.readVarInt();
            long consumption = buffer.readLong();
            return new SolderingRecipe(id, toppings, pcb, solder, fluid, fluidAmount, output, duration, consumption);
        }

        @Override public void toNetwork(FriendlyByteBuf buffer, SolderingRecipe recipe) {
            writeGroup(buffer, recipe.toppings);
            writeGroup(buffer, recipe.pcb);
            writeGroup(buffer, recipe.solder);
            buffer.writeBoolean(recipe.fluid != null);
            if (recipe.fluid != null) {
                buffer.writeUtf(recipe.fluid.getName());
                buffer.writeVarInt(recipe.fluidAmount);
            }
            buffer.writeItem(recipe.output);
            buffer.writeVarInt(recipe.duration);
            buffer.writeLong(recipe.consumption);
        }

        private static void writeGroup(FriendlyByteBuf buffer, List<WorkshopIngredient> ingredients) {
            buffer.writeVarInt(ingredients.size());
            for (WorkshopIngredient ingredient : ingredients) {
                buffer.writeVarInt(ingredient.count());
                ItemStack[] stacks = ingredient.ingredient().getItems();
                buffer.writeVarInt(stacks.length);
                for (ItemStack stack : stacks) buffer.writeItem(stack);
            }
        }

        private static List<WorkshopIngredient> readGroup(FriendlyByteBuf buffer) {
            int size = buffer.readVarInt();
            List<WorkshopIngredient> ingredients = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                int count = buffer.readVarInt();
                ItemStack[] stacks = new ItemStack[buffer.readVarInt()];
                for (int j = 0; j < stacks.length; j++) stacks[j] = buffer.readItem();
                ingredients.add(new WorkshopIngredient(Ingredient.of(stacks), count));
            }
            return ingredients;
        }
    }

    @Override public String toString() {
        return "SolderingRecipe[" + this.id + ", " + this.output + "]";
    }
}
