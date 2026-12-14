package com.hbm.port.block.dfc;

import com.hbm.port.block.dfc.DfcRegistration.Role;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class DfcMenu extends AbstractContainerMenu {
    final Role role;
    private final DfcEntity entity;
    private final long[] values = new long[10];

    DfcMenu(int id, Inventory inv, Role role, DfcEntity entity) {
        super(DfcRegistration.MENU.get(), id);
        this.role = role;
        this.entity = entity;
        SimpleContainer slots = entity == null ? new SimpleContainer(role.slots) : entity.inventory;
        for (int i = 0; i < role.slots; i++) {
            if (role == Role.INJECTOR) {
                int x = i < 2 ? 26 : 134;
                if (i % 2 == 0) addSlot(new Slot(slots, i, x, 17));
                else addSlot(new Slot(slots, i, x, 53) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            } else if (role == Role.CORE) addSlot(new Slot(slots, i, 62 + i * 18, 53));
            else addSlot(new Slot(slots, i, 80, 17));
        }
        for (int i = 0; i < 36; i++) addSlot(new Slot(inv, (i + 9) % 36, 8 + i % 9 * 18, 84 + i / 9 * 18 + (i >= 27 ? 4 : 0)));
        // Vanilla transmits signed shorts. Preserve every bit of long HE and SPK readings.
        for (int i = 0; i < values.length; i++) {
            for (int shift = 0; shift < (i < 2 ? 64 : 32); shift += 16) sync(i, shift);
        }
    }

    private void sync(int index, int shift) {
        addDataSlot(new DataSlot() {
            @Override public int get() { return (int) (value(index) >>> shift) & 65535; }
            @Override public void set(int v) {
                values[index] = (values[index] & ~(65535L << shift)) | ((v & 65535L) << shift);
            }
        });
    }

    long value(int index) {
        if (entity == null) return values[index];
        return switch (index) {
            case 0 -> entity.power;
            case 1 -> entity.prev;
            case 2 -> entity.watts;
            case 3 -> entity.isOn ? 1 : 0;
            case 4 -> entity instanceof DfcCore core ? core.lastField : 0;
            case 5 -> entity instanceof DfcCore core ? core.lastHeat : 0;
            default -> {
                int tank = (index - 6) / 2;
                if (tank >= entity.tanks.length) yield 0;
                yield index % 2 == 0 ? entity.tanks[tank].getFill() : entity.tanks[tank].getTankType().getId();
            }
        };
    }

    @Override public boolean stillValid(Player player) {
        return entity == null || (entity.isLoaded() && player.distanceToSqr(entity.getBlockPos().getCenter()) <= 64);
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (entity == null || !stillValid(player)) return false;
        if (button == 0 && role == Role.EMITTER) entity.isOn = !entity.isOn;
        else if ((role == Role.EMITTER || role == Role.STABILIZER) && button >= 1 && button <= 100) entity.watts = button;
        else return false;
        entity.setChanged();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (stack.isEmpty() || role.slots == 0) return ItemStack.EMPTY;
        if (index < role.slots ? !moveItemStackTo(stack, role.slots, slots.size(), true)
                : !moveItemStackTo(stack, 0, role.slots, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
