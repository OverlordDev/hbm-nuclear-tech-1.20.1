package com.hbm.port.machine.oil;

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
 * Port of {@code com.hbm.inventory.container.ContainerLiquefactor}. The four machine slots keep the
 * original coordinates: input (35, 54), battery (134, 72) and the two upgrades at (98, 36)/(98, 54).
 * The player inventory uses the original 176 x 204 layout at (8, 122) and (8, 180).
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 100,000 HE and 24,000 mB values are split
 * into low/high 16-bit words instead of being truncated. The battery slot rejects everything because
 * the port has no {@code IBatteryItem} API, and the upgrade slots accept the port's
 * {@link com.hbm.port.machine.assembly.MachineUpgradeItem}, exactly like the original
 * {@code SlotNonRetarded} asked the tile entity.</p>
 */
public class LiquefactorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LiquefactorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(LiquefactorEntity.INVENTORY_SIZE), new SimpleContainerData(LiquefactorEntity.DATA_COUNT));
    }

    public LiquefactorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(LiquefactorRegistration.MACHINE_LIQUEFACTOR_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, LiquefactorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, LiquefactorEntity.DATA_COUNT);

        addSlot(new ValidatedSlot(container, LiquefactorEntity.SLOT_INPUT, 35, 54));
        addSlot(new ValidatedSlot(container, LiquefactorEntity.SLOT_BATTERY, 134, 72));
        addSlot(new ValidatedSlot(container, LiquefactorEntity.SLOT_UPGRADE_SPEED_POWER_A, 98, 36));
        addSlot(new ValidatedSlot(container, LiquefactorEntity.SLOT_UPGRADE_SPEED_POWER_B, 98, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(LiquefactorEntity.DATA_POWER_HIGH) << 16) | (data.get(LiquefactorEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public int progress() { return data.get(LiquefactorEntity.DATA_PROGRESS); }
    public int processTime() { return data.get(LiquefactorEntity.DATA_PROCESS_TIME); }
    public int usage() { return data.get(LiquefactorEntity.DATA_USAGE); }

    public int tankFill() {
        return (data.get(LiquefactorEntity.DATA_FILL_HIGH) << 16) | (data.get(LiquefactorEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int tankCapacity() { return LiquefactorEntity.TANK_CAPACITY; }
    public int tankTypeId() { return data.get(LiquefactorEntity.DATA_TANK_TYPE); }
    public long maxPower() { return LiquefactorEntity.MAX_POWER; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof LiquefactorEntity liquefactor ? liquefactor.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < LiquefactorEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, LiquefactorEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, LiquefactorEntity.INVENTORY_SIZE, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** {@code SlotNonRetarded}: placement validity comes from the tile entity. */
    private static class ValidatedSlot extends Slot {
        ValidatedSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.getContainerSlot(), stack);
        }
    }
}
