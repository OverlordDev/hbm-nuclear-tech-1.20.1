package com.hbm.port.machine.battery;

import com.hbm.port.api.energy.IBatteryItem;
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
 * Port of {@code com.hbm.inventory.container.ContainerBatteryREDD}: the two battery slots at
 * (26, 53) and (80, 53) and the player inventory at y = 99/157 of the 176 x 181 GUI.
 */
public class BatteryReddMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BatteryReddMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(BatteryReddEntity.SLOT_COUNT),
                new SimpleContainerData(BatteryReddEntity.DATA_COUNT));
    }

    public BatteryReddMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(BatteryRegistration.BATTERY_REDD_MENU.get(), id);
        checkContainerSize(container, BatteryReddEntity.SLOT_COUNT);
        checkContainerDataCount(data, BatteryReddEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, BatteryReddEntity.SLOT_DISCHARGE, 26, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });
        this.addSlot(new Slot(container, BatteryReddEntity.SLOT_CHARGE, 80, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 99 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 157));
        this.addDataSlots(data);
    }

    public long power() {
        return BatterySync.join(this.data.get(BatteryReddEntity.DATA_POWER), this.data.get(BatteryReddEntity.DATA_POWER + 1),
                this.data.get(BatteryReddEntity.DATA_POWER + 2), this.data.get(BatteryReddEntity.DATA_POWER + 3));
    }

    public long delta() {
        return BatterySync.join(this.data.get(BatteryReddEntity.DATA_DELTA), this.data.get(BatteryReddEntity.DATA_DELTA + 1),
                this.data.get(BatteryReddEntity.DATA_DELTA + 2), this.data.get(BatteryReddEntity.DATA_DELTA + 3));
    }

    public int redLow() { return this.data.get(BatteryReddEntity.DATA_RED_LOW); }
    public int redHigh() { return this.data.get(BatteryReddEntity.DATA_RED_HIGH); }
    public int priority() { return this.data.get(BatteryReddEntity.DATA_PRIORITY); }

    /** {@code GUIBatteryREDD.mouseClicked}: button 0 low mode, 1 high mode, 2 priority. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof BatteryReddEntity redd)) return false;
        switch (id) {
            case 0 -> { redd.cycleLow(); return true; }
            case 1 -> { redd.cycleHigh(); return true; }
            case 2 -> { redd.cyclePriority(); return true; }
            default -> { return false; }
        }
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < BatteryReddEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, BatteryReddEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, BatteryReddEntity.SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
