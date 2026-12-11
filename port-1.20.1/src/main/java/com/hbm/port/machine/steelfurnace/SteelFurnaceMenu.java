package com.hbm.port.machine.steelfurnace;

import com.hbm.port.machine.ShortSync;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerFurnaceSteel}: three inputs, three smelting result slots. */
public class SteelFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public SteelFurnaceMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(6), new SimpleContainerData(12)); }

    public SteelFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(SteelFurnaceRegistration.STEEL_FURNACE_MENU.get(), id);
        checkContainerSize(container, 6);
        checkContainerDataCount(data, 12);
        this.container = container;
        this.data = data;

        for (int i = 0; i < 3; i++) {
            int lane = i;
            addSlot(new Slot(container, i, 35, 17 + i * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(lane, stack); }
            });
        }
        for (int i = 0; i < 3; i++) addSlot(new FurnaceResultSlot(inventory.player, container, 3 + i, 125, 17 + i * 18));

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public int progress(int lane) { return ShortSync.join(data.get(lane * 2), data.get(lane * 2 + 1)); }
    public int bonus(int lane) { return data.get(6 + lane); }
    public int heat() { return ShortSync.join(data.get(9), data.get(10)); }
    public boolean wasOn() { return data.get(11) != 0; }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** Same ranges as ContainerFurnaceSteel.transferStackInSlot. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 6) {
            if (!moveItemStackTo(stack, 6, slots.size(), true)) return ItemStack.EMPTY;
            if (index >= 3) slot.onQuickCraft(stack, original);
        } else if (!moveItemStackTo(stack, 0, 3, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
