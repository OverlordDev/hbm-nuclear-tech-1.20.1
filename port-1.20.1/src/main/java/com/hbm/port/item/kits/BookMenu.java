package com.hbm.port.item.kits;

import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerBook}: the 2x2 magic crafting grid opened by {@code book_of_}. */
public class BookMenu extends AbstractContainerMenu {
    private final SimpleContainer input = new SimpleContainer(4);
    private final SimpleContainer result = new SimpleContainer(1);

    public BookMenu(int id, Inventory inventory) {
        super(KitRegistration.BOOK_MENU.get(), id);
        this.addSlot(new Slot(this.result, 0, 124, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return !this.getItem().isEmpty(); }
            @Override public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                for (int i = 0; i < 4; i++) {
                    ItemStack in = input.getItem(i);
                    if (!in.isEmpty()) input.removeItem(i, 1);
                }
                input.setChanged();
                BookMenu.this.slotsChanged(input);
            }
        });
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                this.addSlot(new Slot(this.input, col + row * 2, 30 + col * 36, 17 + row * 36) {
                    @Override public void setChanged() {
                        super.setChanged();
                        BookMenu.this.slotsChanged(this.container);
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        this.slotsChanged(this.input);
    }

    public BookMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory);
    }

    public boolean hasResult() {
        return !this.result.getItem(0).isEmpty();
    }

    public ItemStack result() {
        return this.result.getItem(0).copy();
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == this.input) {
            ItemStack out = MagicBookRecipes.match(new ItemStack[]{
                    this.input.getItem(0), this.input.getItem(1), this.input.getItem(2), this.input.getItem(3)});
            this.result.setItem(0, out);
        }
        super.slotsChanged(container);
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack book = new ItemStack(KitRegistration.BOOK_OF.get());
        for (ItemStack stack : player.getInventory().items) if (stack.is(book.getItem())) return true;
        return false;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                ItemStack stack = this.input.getItem(i);
                if (!stack.isEmpty()) player.drop(stack, false);
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 5, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
        } else if (index < 5) {
            if (!this.moveItemStackTo(stack, 5, this.slots.size(), false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 1, 5, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
