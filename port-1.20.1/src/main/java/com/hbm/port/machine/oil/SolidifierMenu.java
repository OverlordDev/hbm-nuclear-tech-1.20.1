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
 * Port of {@code com.hbm.inventory.container.ContainerSolidifier}. The five machine slots keep the
 * original coordinates: output (71, 45), battery (134, 72), upgrades (98, 36)/(98, 54) and the fluid
 * identifier at (71, 72). The player inventory uses the original 176 x 204 layout at (8, 122) and
 * (8, 180).
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 100,000 HE and 24,000 mB values are split
 * into low/high 16-bit words. The output slot is take-only like the original
 * {@code SlotCraftingOutput}, and the battery slot rejects everything because the port has no
 * {@code IBatteryItem} API.</p>
 */
public class SolidifierMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public SolidifierMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SolidifierEntity.INVENTORY_SIZE), new SimpleContainerData(SolidifierEntity.DATA_COUNT));
    }

    public SolidifierMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(LiquefactorRegistration.MACHINE_SOLIDIFIER_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, SolidifierEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, SolidifierEntity.DATA_COUNT);

        addSlot(new ValidatedSlot(container, SolidifierEntity.SLOT_OUTPUT, 71, 45));
        addSlot(new ValidatedSlot(container, SolidifierEntity.SLOT_BATTERY, 134, 72));
        addSlot(new ValidatedSlot(container, SolidifierEntity.SLOT_UPGRADE_SPEED_POWER_A, 98, 36));
        addSlot(new ValidatedSlot(container, SolidifierEntity.SLOT_UPGRADE_SPEED_POWER_B, 98, 54));
        addSlot(new ValidatedSlot(container, SolidifierEntity.SLOT_FLUID_ID, 71, 72));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(SolidifierEntity.DATA_POWER_HIGH) << 16) | (data.get(SolidifierEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public int progress() { return data.get(SolidifierEntity.DATA_PROGRESS); }
    public int processTime() { return data.get(SolidifierEntity.DATA_PROCESS_TIME); }
    public int usage() { return data.get(SolidifierEntity.DATA_USAGE); }

    public int tankFill() {
        return (data.get(SolidifierEntity.DATA_FILL_HIGH) << 16) | (data.get(SolidifierEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int tankCapacity() { return SolidifierEntity.TANK_CAPACITY; }
    public int tankTypeId() { return data.get(SolidifierEntity.DATA_TANK_TYPE); }
    public long maxPower() { return SolidifierEntity.MAX_POWER; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof SolidifierEntity solidifier ? solidifier.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < SolidifierEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, SolidifierEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, SolidifierEntity.INVENTORY_SIZE, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** {@code SlotNonRetarded}/{@code SlotCraftingOutput}: validity comes from the tile entity. */
    private static class ValidatedSlot extends Slot {
        ValidatedSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.getContainerSlot(), stack);
        }
    }
}
