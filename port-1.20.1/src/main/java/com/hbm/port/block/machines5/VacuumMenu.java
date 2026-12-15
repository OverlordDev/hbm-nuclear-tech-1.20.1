package com.hbm.port.block.machines5;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class VacuumMenu extends AbstractContainerMenu {
    final MachineEntity machine;

    VacuumMenu(int id, Inventory player, FriendlyByteBuf buffer) {
        this(id, player, (MachineEntity) player.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    VacuumMenu(int id, Inventory player, MachineEntity m) {
        super(Machines5Registration.MENU.get(), id);
        machine = m;
        addSlot(new Slot(m.inventory, 0, 26, 90));
        for (int i = 1; i <= 10; i++) {
            int x = i < 3 ? 44 : 80 + (i - 3) / 2 * 18;
            addSlot(new Slot(m.inventory, i, x, i % 2 == 1 ? 90 : 108) {
                @Override public boolean isActive() { return getContainerSlot() > 2; }
                @Override public boolean mayPlace(ItemStack stack) { return isActive() && getContainerSlot() % 2 == 1; }
            });
        }
        addSlot(new Slot(m.inventory, 11, 26, 108));
        for (int i = 0; i < 27; i++) addSlot(new Slot(player, i + 9, 8 + i % 9 * 18, 156 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(player, i, 8 + i * 18, 214));
    }

    @Override public boolean stillValid(Player player) {
        return player.level().getBlockEntity(machine.getBlockPos()) == machine
                && player.distanceToSqr(machine.getBlockPos().getCenter()) <= 12D * 12D;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index <= 10) {
            if (!moveItemStackTo(stack, 11, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            for (int i : new int[]{0, 1, 3, 5, 7, 9}) if (moveItemStackTo(stack, i, i + 1, false)) break;
            if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }
}
