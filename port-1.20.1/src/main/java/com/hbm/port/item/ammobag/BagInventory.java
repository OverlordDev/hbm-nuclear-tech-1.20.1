package com.hbm.port.item.ammobag;

import com.hbm.port.item.miscitems.ToolboxItem;
import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * {@code ItemAmmoBag.InventoryAmmoBag} / {@code ItemCasingBag.InventoryCasingBag}: a live view of the bag item's
 * {@code items} NBT list (slot byte + saved stack, the same layout as the toolbox). Every change writes straight
 * back to the stack.
 */
public class BagInventory implements Container {
    public final ItemStack box;
    public final ItemStack[] slots;
    private final Predicate<ItemStack> valid;

    public BagInventory(ItemStack box, int size, Predicate<ItemStack> valid) {
        this.box = box;
        this.slots = new ItemStack[size];
        this.valid = valid;
        Arrays.fill(this.slots, ItemStack.EMPTY);
        if (!box.hasTag()) box.setTag(new CompoundTag());
        ItemStack[] stored = ToolboxItem.readStacks(box, size);
        if (stored != null) System.arraycopy(stored, 0, this.slots, 0, size);
    }

    @Override public int getContainerSize() { return this.slots.length; }
    @Override public boolean isEmpty() { return Arrays.stream(this.slots).allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.slots[slot]; }
    @Override public int getMaxStackSize() { return 64; }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = this.slots[slot];
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (amount >= stack.getCount()) {
            this.slots[slot] = ItemStack.EMPTY;
            this.setChanged();
            return stack;
        }
        ItemStack result = stack.split(amount);
        this.setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = this.slots[slot];
        this.slots[slot] = ItemStack.EMPTY;
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!stack.isEmpty() && stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.slots[slot] = stack;
        this.setChanged();
    }

    @Override
    public void setChanged() {
        for (int i = 0; i < this.slots.length; i++) {
            if (!this.slots[i].isEmpty() && this.slots[i].getCount() <= 0) this.slots[i] = ItemStack.EMPTY;
        }
        this.box.getOrCreateTag().put(ToolboxItem.ITEMS_KEY, ToolboxItem.makeItemsList(this.slots));
    }

    @Override public boolean stillValid(Player player) { return true; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return this.valid.test(stack); }

    @Override
    public void clearContent() {
        Arrays.fill(this.slots, ItemStack.EMPTY);
        this.setChanged();
    }

    public boolean hasCustomName() { return this.box.hasCustomHoverName(); }
}
