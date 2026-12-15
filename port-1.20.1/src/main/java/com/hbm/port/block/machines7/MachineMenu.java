package com.hbm.port.block.machines7;

import com.hbm.port.block.machines7.Machines7Registration.Kind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class MachineMenu extends AbstractContainerMenu {
    final MachineEntity machine;
    final int height;
    MachineMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (MachineEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }
    MachineMenu(int id, Inventory inv, MachineEntity m) {
        super(Machines7Registration.MENU.get(), id);
        machine = m;
        switch (m.kind) {
            case SIREN -> { height = 166; addSlot(new Slot(m, 0, 8, 35)); }
            case DRUM -> {
                height = 234;
                int slot = 0;
                for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) {
                    if (x + y > 1 && x + y < 9 && Math.abs(x - y) < 4) addSlot(new Slot(m, slot++, 35 + 18 * x, 24 + 18 * y));
                }
            }
            case TAPE -> {
                height = 186;
                for (int i = 0; i < 12; i++) checked(i, 35 + 18 * (i % 6), 27 + 18 * (i / 6));
            }
            case COMPUTER -> {
                height = 211;
                checked(0, 152, 81);
                checked(1, 35, 80);
                for (int i = 0; i < 3; i++) checked(2 + i, 8 + 18 * i, 27);
                for (int i = 0; i < 3; i++) checked(5 + i, 80 + 18 * i, 27);
            }
            default -> throw new IllegalArgumentException(m.kind.id);
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, 8 + 18 * (i % 9), height - 82 + 18 * (i / 9)));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + 18 * i, height - 24));
    }
    private void checked(int i, int x, int y) {
        addSlot(new Slot(machine, i, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return machine.canPlaceItem(i, stack); }
        });
    }
    @Override public boolean stillValid(Player player) { return machine.stillValid(player); }
    @Override public boolean clickMenuButton(Player player, int index) {
        if (machine.kind != Kind.COMPUTER || !stillValid(player) || index < 0 || index > Computation.RECIPES.size()) return false;
        machine.recipe = index == 0 ? null : Computation.RECIPES.get(index - 1);
        machine.setChanged();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int i) {
        Slot slot = slots.get(i);
        ItemStack s = slot.getItem(), copy = s.copy();
        int n = machine.kind.slots;
        if (i < n ? !moveItemStackTo(s, n, slots.size(), true) : !moveItemStackTo(s, 0, n, false)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, s);
        return copy;
    }
}
