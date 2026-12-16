package com.hbm.port.item.miscitems;

import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ItemToolBox.InventoryToolBox}: 24-slot live view of the toolbox item NBT. */
public class ToolboxInventory implements Container {
    public final Player player;
    public final ItemStack target;
    public final ItemStack[] slots = new ItemStack[ToolboxItem.BOX_SIZE];

    public ToolboxInventory(Player player, ItemStack box) {
        this.player = player;
        this.target = box;
        Arrays.fill(this.slots, ItemStack.EMPTY);
        if (!box.hasTag()) box.setTag(new CompoundTag());
        ItemStack[] fromNbt = ToolboxItem.readStacks(box, this.slots.length);
        if (fromNbt != null) System.arraycopy(fromNbt, 0, this.slots, 0, this.slots.length);
    }

    public boolean hasCustomName() {
        return this.target.hasCustomHoverName();
    }

    @Override public int getContainerSize() { return ToolboxItem.BOX_SIZE; }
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
        if (!this.target.hasTag()) this.target.setTag(new CompoundTag());
        CompoundTag tag = this.target.getTag().copy();
        tag.put(ToolboxItem.ITEMS_KEY, ToolboxItem.makeItemsList(this.slots));
        if (ToolboxItem.compressedSize(tag) > ToolboxItem.NBT_LIMIT) {
            this.player.sendSystemMessage(Component.literal(
                    "Warning: Container NBT exceeds 6kB, contents will be ejected!").withStyle(ChatFormatting.RED));
            ToolboxItem.ejectStacks(this.player, this.slots);
            this.target.setTag(new CompoundTag());
        } else {
            this.target.setTag(tag);
        }
    }

    @Override
    public boolean stillValid(Player player) { return true; }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !(stack.getItem() instanceof ToolboxItem);
    }

    @Override
    public void startOpen(Player player) { }

    @Override
    public void stopOpen(Player player) {
        if (this.target.hasTag()) {
            CompoundTag tag = this.target.getTag();
            tag.remove("isOpen");
            tag.putInt("rand", player.level().random.nextInt());
        }
        player.inventoryMenu.broadcastChanges();
    }

    @Override
    public void clearContent() {
        Arrays.fill(this.slots, ItemStack.EMPTY);
        this.setChanged();
    }
}
