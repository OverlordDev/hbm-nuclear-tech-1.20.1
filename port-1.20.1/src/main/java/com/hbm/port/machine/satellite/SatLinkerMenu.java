package com.hbm.port.machine.satellite;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineSatLinker}: three chip slots at
 * (44, 36), (80, 36) and (116, 36); the player inventory starts at y 104/162 and the panel is
 * 176 x 186.
 */
public class SatLinkerMenu extends AbstractContainerMenu {
    private final Container container;

    public SatLinkerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SatLinkerEntity.SLOT_COUNT));
    }

    public SatLinkerMenu(int id, Inventory inventory, Container container) {
        super(SatelliteRegistration.SAT_LINKER_MENU.get(), id);
        checkContainerSize(container, SatLinkerEntity.SLOT_COUNT);
        this.container = container;

        addSlot(new Slot(container, SatLinkerEntity.SLOT_SOURCE, 44, 36));
        addSlot(new Slot(container, SatLinkerEntity.SLOT_TARGET, 80, 36));
        addSlot(new Slot(container, SatLinkerEntity.SLOT_RANDOM, 116, 36));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
    }

    public Container linkerContainer() { return this.container; }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= SatLinkerEntity.SLOT_SOURCE) {
            if (!this.moveItemStackTo(stack, SatLinkerEntity.SLOT_TARGET, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, SatLinkerEntity.SLOT_SOURCE, SatLinkerEntity.SLOT_SOURCE + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
