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

/** Port of {@code ContainerRBMKAutoloader}: 3 x 3 fuel input, 3 x 3 take-only output and cycle buttons. */
public class RbmkAutoloaderMenu extends AbstractContainerMenu {
    public static final int BUTTON_MINUS = 0;
    public static final int BUTTON_PLUS = 1;
    private final Container container;
    private final ContainerData data;
    private final RbmkAutoloaderEntity loader;

    public RbmkAutoloaderMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RbmkAutoloaderEntity.SLOT_COUNT),
                new SimpleContainerData(RbmkAutoloaderEntity.DATA_COUNT), null);
    }

    public RbmkAutoloaderMenu(int id, Inventory inventory, Container container, ContainerData data, RbmkAutoloaderEntity loader) {
        super(RbmkAuxRegistration.RBMK_AUTOLOADER_MENU.get(), id);
        checkContainerSize(container, RbmkAutoloaderEntity.SLOT_COUNT);
        checkContainerDataCount(data, RbmkAutoloaderEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.loader = loader;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) addSlot(new Slot(container, col + row * 3, 17 + col * 18, 18 + row * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, 9 + col + row * 3, 107 + col * 18, 18 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 100 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 158));
        addDataSlots(data);
    }

    public int cycle() { return this.data.get(0); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.loader == null) return false;
        if (id == BUTTON_MINUS) {
            this.loader.adjustCycle(-5);
            return true;
        }
        if (id == BUTTON_PLUS) {
            this.loader.adjustCycle(5);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < RbmkAutoloaderEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, RbmkAutoloaderEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 9, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
