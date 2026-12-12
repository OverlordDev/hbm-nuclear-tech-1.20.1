package com.hbm.port.machine.rbmk;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerRBMKHeater}: one identifier slot at (41, 45) and six synced tank fields. */
public class RbmkHeaterMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public RbmkHeaterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(RbmkHeaterEntity.DATA_COUNT));
    }

    public RbmkHeaterMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(RbmkAuxRegistration.RBMK_HEATER_MENU.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, RbmkHeaterEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, 0, 41, 45));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    public int feedFill() { return this.data.get(0); }
    public int feedMax() { return this.data.get(1); }
    public int steamFill() { return this.data.get(2); }
    public int steamMax() { return this.data.get(3); }
    public int feedType() { return this.data.get(4); }
    public int steamType() { return this.data.get(5); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
