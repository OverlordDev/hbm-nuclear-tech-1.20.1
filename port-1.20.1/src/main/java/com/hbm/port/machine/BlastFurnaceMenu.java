package com.hbm.port.machine;

import com.hbm.port.HbmPort;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BlastFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    public BlastFurnaceMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(5), new SimpleContainerData(5)); }
    public BlastFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(HbmPort.BLAST_FURNACE_MENU.get(), id);
        checkContainerSize(container, 5); checkContainerDataCount(data, 5);
        this.container = container; this.data = data;
        addSlot(new Slot(container, 0, 80, 81) { @Override public boolean mayPlace(ItemStack stack) { return BlastFurnaceProcess.fuelValue(stack) > 0; } });
        addSlot(new Slot(container, 1, 80, 27));
        addSlot(new Slot(container, 2, 80, 45));
        addSlot(new Slot(container, 3, 134, 72) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        addSlot(new Slot(container, 4, 134, 90) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        addDataSlots(data);
    }
    public int fuel() { return data.get(0) * 2; }
    public int progress() { return data.get(1); }
    public int speed() { return data.get(2); }
    public int air() { return data.get(3); }
    public int flue() { return data.get(4); }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < 5) {
            if (!moveItemStackTo(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
        } else if (BlastFurnaceProcess.fuelValue(stack) > 0) {
            if (!moveItemStackTo(stack, 0, 1, false) && !moveItemStackTo(stack, 1, 3, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 1, 3, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
