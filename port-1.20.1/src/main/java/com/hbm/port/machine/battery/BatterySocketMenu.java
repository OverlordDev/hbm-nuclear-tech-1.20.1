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
 * Port of {@code com.hbm.inventory.container.ContainerBatterySocket}: the single battery slot at
 * (35, 35), the player inventory at y = 99/157 of the 176 x 181 GUI and the shared mode/priority
 * buttons. The slot accepts only {@link IBatteryItem}, like {@code SlotNonRetarded}.
 */
public class BatterySocketMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BatterySocketMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(BatterySocketEntity.DATA_COUNT));
    }

    public BatterySocketMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(BatteryRegistration.BATTERY_SOCKET_MENU.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, BatterySocketEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, BatterySocketEntity.SLOT_BATTERY, 35, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 99 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 157));
        this.addDataSlots(data);
    }

    public long power() {
        return BatterySync.join(this.data.get(BatterySocketEntity.DATA_POWER), this.data.get(BatterySocketEntity.DATA_POWER + 1),
                this.data.get(BatterySocketEntity.DATA_POWER + 2), this.data.get(BatterySocketEntity.DATA_POWER + 3));
    }

    public long maxPower() {
        return BatterySync.join(this.data.get(BatterySocketEntity.DATA_MAX), this.data.get(BatterySocketEntity.DATA_MAX + 1),
                this.data.get(BatterySocketEntity.DATA_MAX + 2), this.data.get(BatterySocketEntity.DATA_MAX + 3));
    }

    public long delta() {
        return BatterySync.join(this.data.get(BatterySocketEntity.DATA_DELTA), this.data.get(BatterySocketEntity.DATA_DELTA + 1),
                this.data.get(BatterySocketEntity.DATA_DELTA + 2), this.data.get(BatterySocketEntity.DATA_DELTA + 3));
    }

    public int redLow() { return this.data.get(BatterySocketEntity.DATA_RED_LOW); }
    public int redHigh() { return this.data.get(BatterySocketEntity.DATA_RED_HIGH); }
    public int priority() { return this.data.get(BatterySocketEntity.DATA_PRIORITY); }
    public boolean hasBattery() { return this.data.get(BatterySocketEntity.DATA_BATTERY) != 0; }

    /** {@code GUIBatterySocket.mouseClicked}: button 0 low mode, 1 high mode, 2 priority. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof BatterySocketEntity socket)) return false;
        switch (id) {
            case 0 -> { socket.cycleLow(); return true; }
            case 1 -> { socket.cycleHigh(); return true; }
            case 2 -> { socket.cyclePriority(); return true; }
            default -> { return false; }
        }
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
