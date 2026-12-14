package com.hbm.port.block.watz;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class WatzMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    WatzMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(24)); }
    WatzMenu(int id, Inventory inventory, Container container) {
        super(WatzRegistration.MENU.get(), id);
        this.container = container;
        data = container instanceof WatzEntity core ? new ContainerData() {
            @Override public int getCount() { return 15; }
            @Override public void set(int index, int value) { }
            @Override public int get(int i) {
                if (i == 14) return (core.on ? 1 : 0) | (core.locked ? 2 : 0);
                if (i >= 10) return (int) (Double.doubleToLongBits(core.baseFlux + core.reactionFlux) >>> ((i - 10) * 16)) & 65535;
                int value = i < 8 ? core.display[i / 2] : core.displayHeat;
                return value >>> ((i % 2) * 16) & 65535;
            }
        } : new SimpleContainerData(15);
        addDataSlots(data);
        int slot = 0;
        for (int y = 0; y < 6; y++) {
            for (int x = 0; x < 6; x++) {
                if (x + y < 2 || x + y > 8 || Math.abs(x - y) > 3) continue;
                addSlot(new Slot(container, slot++, 17 + x * 18, 8 + y * 18) {
                    @Override public int getMaxStackSize() { return 1; }
                    @Override public boolean mayPlace(ItemStack stack) {
                        return stack.getItem() instanceof WatzPellet pellet && !pellet.depleted && container.canPlaceItem(getContainerSlot(), stack);
                    }
                });
            }
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, 147 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 205));
    }

    int value(int i) { return (data.get(i * 2) & 65535) | (data.get(i * 2 + 1) << 16); }
    double flux() { return Double.longBitsToDouble(Integer.toUnsignedLong(value(5)) | ((long) value(6) << 32)); }
    boolean on() { return (data.get(14) & 1) != 0; }
    boolean locked() { return (data.get(14) & 2) != 0; }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || !stillValid(player) || !(container instanceof WatzEntity core)) return false;
        core.toggleLock();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < 24 ? !moveItemStackTo(stack, 24, slots.size(), true) : !moveItemStackTo(stack, 0, 24, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
