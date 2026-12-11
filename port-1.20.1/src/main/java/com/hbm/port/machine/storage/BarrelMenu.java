package com.hbm.port.machine.storage;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerBarrel}: six slots at the original coordinates, the player inventory at
 * y = 84/142 of the 176 x 166 GUI, plus the five synced values the screen needs (mode, fill,
 * capacity, fluid colour, fluid id).
 */
public class BarrelMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BarrelMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(6), new SimpleContainerData(5)); }

    public BarrelMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(BarrelRegistration.BARREL_MENU.get(), id);
        checkContainerSize(container, 6);
        checkContainerDataCount(data, 5);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, 0, 8, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        this.addSlot(new Slot(container, 1, 8, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        this.addSlot(new Slot(container, 2, 35, 17));
        this.addSlot(new Slot(container, 3, 35, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        this.addSlot(new Slot(container, 4, 125, 17));
        this.addSlot(new Slot(container, 5, 125, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    public int mode() { return this.data.get(0); }
    public int fill() { return this.data.get(1); }
    public int capacity() { return this.data.get(2); }
    public int color() { return this.data.get(3); }
    public int fluidId() { return this.data.get(4); }

    /** {@code GUIBarrel.mouseClicked}: button 0 cycles the mode through {@code AuxButtonPacket 0}. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && this.container instanceof BarrelEntity barrel) {
            barrel.cycleMode();
            return true;
        }
        return false;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < 6) {
            if (!this.moveItemStackTo(stack, 6, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 2, 5, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
