package com.hbm.port.machine.rbmk;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerRBMKStorage}: four columns of three rod slots at the original coordinates. */
public class RbmkStorageMenu extends AbstractContainerMenu {
    private final Container container;

    public RbmkStorageMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RbmkStorageEntity.SLOT_COUNT));
    }

    public RbmkStorageMenu(int id, Inventory inventory, Container container) {
        super(RbmkAuxRegistration.RBMK_STORAGE_MENU.get(), id);
        checkContainerSize(container, RbmkStorageEntity.SLOT_COUNT);
        this.container = container;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) addSlot(new Slot(container, row + col * 3, 32 + 32 * col, 29 + 16 * row));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < RbmkStorageEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, RbmkStorageEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, RbmkStorageEntity.SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
