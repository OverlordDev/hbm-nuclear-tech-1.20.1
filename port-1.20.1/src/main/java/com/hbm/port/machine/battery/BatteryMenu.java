package com.hbm.port.machine.battery;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineBattery}: the two slots at (26, 17)
 * and (26, 53) and the original 176 x 166 player inventory layout.
 *
 * <p>The original used a block-agnostic container; the port keeps that, so {@code machine_battery},
 * the potato, lithium, schrabidium and dineutronium batteries all open this menu. Power, capacity
 * and delta are 64-bit values, so they travel as four 16-bit words each.</p>
 */
public class BatteryMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BatteryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(BatteryEntity.SLOT_COUNT),
                new SimpleContainerData(BatteryEntity.DATA_COUNT));
    }

    public BatteryMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(BatteryRegistration.BATTERY_MENU.get(), id);
        checkContainerSize(container, BatteryEntity.SLOT_COUNT);
        checkContainerDataCount(data, BatteryEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, BatteryEntity.SLOT_DISCHARGE, 26, 17));
        this.addSlot(new Slot(container, BatteryEntity.SLOT_CHARGE, 26, 53));

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    public long power() {
        return BatterySync.join(this.data.get(BatteryEntity.DATA_POWER), this.data.get(BatteryEntity.DATA_POWER + 1),
                this.data.get(BatteryEntity.DATA_POWER + 2), this.data.get(BatteryEntity.DATA_POWER + 3));
    }

    public long maxPower() {
        return BatterySync.join(this.data.get(BatteryEntity.DATA_MAX), this.data.get(BatteryEntity.DATA_MAX + 1),
                this.data.get(BatteryEntity.DATA_MAX + 2), this.data.get(BatteryEntity.DATA_MAX + 3));
    }

    public long delta() {
        return BatterySync.join(this.data.get(BatteryEntity.DATA_DELTA), this.data.get(BatteryEntity.DATA_DELTA + 1),
                this.data.get(BatteryEntity.DATA_DELTA + 2), this.data.get(BatteryEntity.DATA_DELTA + 3));
    }

    public int redLow() { return this.data.get(BatteryEntity.DATA_RED_LOW); }
    public int redHigh() { return this.data.get(BatteryEntity.DATA_RED_HIGH); }
    public int priority() { return this.data.get(BatteryEntity.DATA_PRIORITY); }

    /** {@code GUIMachineBattery.mouseClicked}: button 0 cycles the low mode, 1 the high mode, 2 the priority. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof BatteryEntity battery)) return false;
        switch (id) {
            case 0 -> { battery.cycleLow(); return true; }
            case 1 -> { battery.cycleHigh(); return true; }
            case 2 -> { battery.cyclePriority(); return true; }
            default -> { return false; }
        }
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < BatteryEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, BatteryEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, BatteryEntity.SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
