package com.hbm.port.machine.anvil;

import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.inventory.RecipesCommon.AStack} for the anvil: either a fixed
 * item stack or an item tag, plus the required count. Counts are kept separately, exactly
 * like the original AStack, so matching never depends on the stack size.
 */
public class AnvilIngredient {
    @Nullable private final ItemStack stack;
    @Nullable private final TagKey<Item> tag;
    public int stacksize;

    public AnvilIngredient(ItemStack stack) {
        this(stack, stack.getCount());
    }

    public AnvilIngredient(ItemStack stack, int count) {
        this.stack = stack.copy();
        this.stack.setCount(1);
        this.tag = null;
        this.stacksize = count;
    }

    public AnvilIngredient(TagKey<Item> tag) {
        this(tag, 1);
    }

    public AnvilIngredient(TagKey<Item> tag, int count) {
        this.stack = null;
        this.tag = tag;
        this.stacksize = count;
    }

    public static AnvilIngredient tag(String tag, int count) {
        return new AnvilIngredient(TagKey.create(Registries.ITEM, new ResourceLocation(tag)), count);
    }

    public boolean matches(ItemStack input) {
        if (input.isEmpty()) return false;
        if (this.tag != null) return input.is(this.tag);
        return ItemStack.isSameItemSameTags(input, this.stack);
    }

    public AnvilIngredient copy() {
        return this.tag != null ? new AnvilIngredient(this.tag, this.stacksize) : new AnvilIngredient(this.stack, this.stacksize);
    }

    public boolean isItem() {
        return this.stack != null;
    }

    /** Single stack used for display and for the recipe browser's inventory count. */
    /** Every stack that satisfies this ingredient, at the required count. For recipe viewers. */
    public java.util.List<ItemStack> displayStacks() {
        if (this.stack != null) return java.util.List.of(this.stack.copyWithCount(this.stacksize));
        if (this.tag == null) return java.util.List.of();
        return ForgeRegistries.ITEMS.tags().getTag(this.tag).stream()
                .map(item -> new ItemStack(item, this.stacksize)).toList();
    }

    public ItemStack displayStack() {
        if (this.stack != null) return this.stack.copy();
        return this.tag == null ? new ItemStack(Items.BARRIER)
                : ForgeRegistries.ITEMS.tags().getTag(this.tag).stream().findFirst()
                        .map(ItemStack::new).orElseGet(() -> new ItemStack(Items.BARRIER));
    }
}
