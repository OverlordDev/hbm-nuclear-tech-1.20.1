package com.hbm.port.machine.keyforgemisc;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineKeyForge}. Slots 0, 1 and 2 sit at
 * x 44, 80 and 116 on y 36, the player inventory starts at (8, 104) and the hotbar at (8, 162) on
 * the original 176 x 186 background.
 *
 * <p>{@code transferStackInSlot} keeps the original (odd) rule: shift-clicking slot 0 moves the
 * stack into the player inventory, while shift-clicking any other index moves it into slot 0
 * only. Slots 1 and 2 can therefore only be filled by hand, which is the original behaviour.</p>
 */
public class KeyForgeMenu extends AbstractContainerMenu {
    private final Container container;

    public KeyForgeMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(KeyForgeEntity.SLOT_COUNT));
    }

    public KeyForgeMenu(int id, Inventory inventory, Container container) {
        super(KeyForgeMiscRegistration.MACHINE_KEYFORGE_MENU.get(), id);
        checkContainerSize(container, KeyForgeEntity.SLOT_COUNT);
        this.container = container;

        this.addSlot(new Slot(container, 0, 44, 36));
        this.addSlot(new Slot(container, 1, 80, 36));
        this.addSlot(new Slot(container, 2, 116, 36));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 104 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column, 8 + column * 18, 162));
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code ContainerMachineKeyForge.transferStackInSlot}, including the original one-slot rules. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= 0) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
