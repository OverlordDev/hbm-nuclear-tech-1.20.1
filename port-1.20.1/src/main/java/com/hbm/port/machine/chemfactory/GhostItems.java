package com.hbm.port.machine.chemfactory;

import net.minecraft.world.item.ItemStack;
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
}
