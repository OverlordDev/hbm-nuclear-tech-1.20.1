package com.hbm.port.block.soyuz;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class SoyuzMenu extends AbstractContainerMenu {
    final Layout layout;
    private final Container machine;
    final DataSlot[] values = new DataSlot[12];

    SoyuzMenu(int id, Inventory inv, FriendlyByteBuf buf) { this(id, inv, buf.readEnum(Layout.class), null); }

    SoyuzMenu(int id, Inventory inv, Layout layout, Container container) {
        super(SoyuzRegistration.MENU.get(), id);
        this.layout = layout;
        machine = container == null ? new SimpleContainer(layout.slots) : container;
        boolean lambda = layout == Layout.LAMBDA;
        boolean capsule = layout == Layout.CAPSULE;
        if (capsule) {
            for (int i = 0; i < 18; i++) addSlot(new Slot(machine, i, 62 + i % 6 * 18, 18 + i / 6 * 18));
            addSlot(new Slot(machine, 18, 17, 36));
        } else {
            int[][] coords = lambda ? new int[][]{{35,17},{53,17},{107,80},{107,98},{125,80},{125,98},{89,80}}
                    : new int[][]{{98,80},{80,80},{98,26},{80,26},{152,98},{152,116},{170,98},{170,116},{134,98}};
            for (int i = 0; i < layout.slots; i++) {
                int x = i < coords.length ? coords[i][0] : 44 - (i - 9) / 6 * 18;
                int y = i < coords.length ? coords[i][1] : 26 + (i - 9) % 6 * 18;
                addSlot(new Slot(machine, i, x, y) {
                    @Override public boolean mayPlace(ItemStack stack) { return machine.canPlaceItem(getContainerSlot(), stack); }
                });
            }
        }
        int x = capsule || lambda ? 8 : 17;
        int y = capsule ? 104 : lambda ? 144 : 162;
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, x + i % 9 * 18, y + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, x + i * 18, y + 58));
        for (int i = 0; i < values.length; i++) values[i] = addDataSlot(DataSlot.standalone());
    }

    @Override public void broadcastChanges() {
        if (machine instanceof PadEntity pad) {
            values[0].set(layout == Layout.LEGACY && !pad.starting ? 0 : pad.countdown);
            values[1].set(pad instanceof LambdaPadEntity lambda ? (lambda.autolaunch ? 1 : 0) : (pad.cargoMode ? 1 : 0));
            values[2].set(pad instanceof SoyuzPadEntity soyuz ? soyuz.soyuzStatus.ordinal() : pad instanceof LambdaPadEntity l && l.erected ? 1 : 0);
            for (int i = 0; i < 3; i++) {
                int value = i == 0 ? (int) pad.power : pad.tanks[i - 1].getFill();
                values[3 + 2*i].set(value & 65535);
                values[4 + 2*i].set(value >>> 16);
                values[9+i].set(value >= (i == 0 ? layout == Layout.LEGACY ? 750_000 : 10_000 : pad.fuelRequired()) ? 1 : 0);
            }
        }
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(machine instanceof PadEntity pad) || !stillValid(player)) return false;
        if (button == 0) pad.launch();
        else if (button == 1 || button == 2) {
            if (pad instanceof LambdaPadEntity l) l.autolaunch = button == 2;
            else pad.cargoMode = button == 2;
        } else return false;
        pad.setChanged();
        return true;
    }

    @Override public boolean stillValid(Player player) { return machine.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < layout.slots ? !moveItemStackTo(stack, layout.slots, slots.size(), true)
                : !moveItemStackTo(stack, 0, layout.slots, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
