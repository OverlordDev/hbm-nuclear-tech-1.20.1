package com.hbm.port.block.reactorleft;

import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class RtgFurnaceMenu extends AbstractContainerMenu {
    private final Container furnace;
    private final ContainerData data;

    RtgFurnaceMenu(int id, Inventory inv) { this(id, inv, new SimpleContainer(5), new SimpleContainerData(1)); }

    RtgFurnaceMenu(int id, Inventory inv, Container furnace, ContainerData data) {
        super(ReactorLeftRegistration.MENU.get(), id);
        this.furnace = furnace;
        this.data = data;
        addSlot(new Slot(furnace, 0, 56, 17));
        for (int i = 0; i < 3; i++) addSlot(new Slot(furnace, i + 1, 38 + 18 * i, 53));
        addSlot(new Slot(furnace, 4, 116, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, 9 + i, 8 + i % 9 * 18, 84 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 142));
        addDataSlots(data);
    }

    boolean powered() {
        for (int i = 1; i <= 3; i++) if (furnace.getItem(i).getItem() instanceof RtgPelletItem) return true;
        return false;
    }

    int scaledProgress() { return data.get(0) * 24 / RtgFurnaceEntity.SPEED; }
    @Override public boolean stillValid(Player player) { return furnace.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        if (!(index < 5 ? moveItemStackTo(stack, 5, slots.size(), true) : moveItemStackTo(stack, 0, 4, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
