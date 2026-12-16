package com.hbm.port.machine.chemfactory;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Port of {@code RecipesCommon.AStack.extractForCyclingDisplay(20)} for the port's ingredient-based
 * recipes: the original cycled through {@code extractForNEI()} every 20 * 50 ms, i.e.
 * {@code list.get((int) (now % (1000 * size) / 1000))}. The port's {@code Ingredient.getItems()}
 * is the {@code extractForNEI} list; the count comes from the recipe input.
 */
public final class GhostItems {
    /** Original cycle passed by the chemical factory GUI. */
    public static final int CYCLE = 20;

    private GhostItems() { }

    public static ItemStack cyclingStack(Ingredient ingredient, int count, long millis) {
        if (ingredient == null) return ItemStack.EMPTY;
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) return ItemStack.EMPTY;
        long cycleMillis = CYCLE * 50L;
        int index = (int) (millis % (cycleMillis * items.length) / cycleMillis);
        ItemStack stack = items[index].copy();
        stack.setCount(Math.max(1, count));
        return stack;
    }

    public static ItemStack cyclingStack(Ingredient ingredient, int count) {
        return cyclingStack(ingredient, count, System.currentTimeMillis());
    }

    /**
     * Original {@code extractForCyclingDisplay(20)} for a concrete {@code extractForNEI()} list
     * (ore-dictionary style inputs of rock mill, precise assembler and plasma forge).
     */
    public static ItemStack cyclingStack(List<ItemStack> stacks, int count, long millis) {
        if (stacks == null || stacks.isEmpty()) return ItemStack.EMPTY;
        long cycleMillis = CYCLE * 50L;
        int index = (int) (millis % (cycleMillis * stacks.size()) / cycleMillis);
        ItemStack stack = stacks.get(index).copy();
        stack.setCount(Math.max(1, count));
        return stack;
    }

    public static ItemStack cyclingStack(List<ItemStack> stacks, int count) {
        return cyclingStack(stacks, count, System.currentTimeMillis());
    }

    /** Original {@code GuiInfoContainer.TEMPLATE_FOLDER}: the recipe box fallback icon. */
    public static ItemStack templateFolder() {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "template_folder"));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
