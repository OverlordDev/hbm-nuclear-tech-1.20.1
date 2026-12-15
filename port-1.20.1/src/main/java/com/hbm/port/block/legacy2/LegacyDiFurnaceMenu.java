package com.hbm.port.block.legacy2;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerDiFurnace}: slots 0/1 inputs at (80,18) and
 * (80,54), slot 2 fuel at (8,36), slot 3 result-only output at (134,36), player inventory at
 * (8,84) and hotbar at (8,142) in a 176 x 166 panel. Right-clicking an empty slot 0..2 with an
 * empty cursor cycles that slot's accepted input side through the six directions; the side
 * values are also exposed through the container data so the screen can show them.
 */
public class LegacyDiFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LegacyDiFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(4), new SimpleContainerData(6));
    }

    public LegacyDiFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Legacy2Registration.DIFURNACE_MENU.get(), id);
        checkContainerSize(container, 4);
        checkContainerDataCount(data, 6);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 80, 18));
        addSlot(new Slot(container, 1, 80, 54));
        addSlot(new Slot(container, 2, 8, 36));
        addSlot(new Slot(container, 3, 134, 36) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public int progress() { return data.get(0); }
    public int fuel() { return data.get(1); }
    public int sideUpper() { return data.get(2); }
    public int sideLower() { return data.get(3); }
    public int sideFuel() { return data.get(4); }
    public boolean canProcessNow() { return data.get(5) != 0; }

    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= 0 && slotId < 3 && button == 1 && type == ClickType.PICKUP) {
            Slot slot = slots.get(slotId);
            if (!slot.hasItem() && getCarried().isEmpty()) {
                if (!player.level().isClientSide && container instanceof LegacyDiFurnaceEntity furnace) {
                    if (slotId == 0) furnace.cycleSide(0);
                    if (slotId == 1) furnace.cycleSide(1);
                    if (slotId == 2) furnace.cycleSide(2);
                }
                return;
            }
        }
        super.clicked(slotId, button, type, player);
    }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index <= 3) {
            if (!moveItemStackTo(stack, 4, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 3, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
