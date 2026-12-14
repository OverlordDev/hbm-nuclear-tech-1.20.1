package com.hbm.port.machine.battery;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.inventory.container.ContainerBarrel} for the BAT9000: the six original
 * slots at (8, 17), (8, 53), (35, 17), (35, 53), (125, 17) and (125, 53) and the 176 x 166 player
 * inventory layout. Fill and capacity are split into 16-bit words because 2,048,000 overflows the
 * short a data slot carries.
 */
public class BatteryTankMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BatteryTankMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(6), new SimpleContainerData(BatteryTankEntity.DATA_COUNT));
    }

    public BatteryTankMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(BatteryRegistration.BATTERY_TANK_MENU.get(), id);
        checkContainerSize(container, 6);
        checkContainerDataCount(data, BatteryTankEntity.DATA_COUNT);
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

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    public int mode() { return this.data.get(BatteryTankEntity.DATA_MODE); }

    public int fill() {
        return ((this.data.get(BatteryTankEntity.DATA_FILL_HIGH) & 0xFFFF) << 16)
                | (this.data.get(BatteryTankEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int capacity() {
        return ((this.data.get(BatteryTankEntity.DATA_CAPACITY_HIGH) & 0xFFFF) << 16)
                | (this.data.get(BatteryTankEntity.DATA_CAPACITY_LOW) & 0xFFFF);
    }

    public int fluidId() { return this.data.get(BatteryTankEntity.DATA_TYPE); }
    public int color() { return this.data.get(BatteryTankEntity.DATA_COLOR); }

    /** {@code GUIBarrel.mouseClicked}: button 0 cycles the barrel mode. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && this.container instanceof BatteryTankEntity tank) {
            tank.cycleMode();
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
        } else if (!this.moveItemStackTo(stack, 2, 5, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
