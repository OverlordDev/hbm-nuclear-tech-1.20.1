package com.hbm.port.block.deco2;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class CabinetMenu extends AbstractContainerMenu {
    private final Container cabinet;

    CabinetMenu(int id, Inventory inv, Container cabinet) {
        super(Deco2PropsRegistration.MENU.get(), id);
        this.cabinet = cabinet;
        cabinet.startOpen(inv.player);
        for (int i = 0; i < 8; i++) {
            addSlot(new Slot(cabinet, i, 53 + i % 4 * 18, 18 + i / 4 * 36) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, 8 + i % 9 * 18, 88 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 146));
    }

    @Override public boolean stillValid(Player player) { return cabinet.stillValid(player); }
    @Override public void removed(Player player) {
        super.removed(player);
        cabinet.stopOpen(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index >= 8) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (stack.isEmpty() || !moveItemStackTo(stack, 8, slots.size(), true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }
}
