package com.hbm.port.block.crate;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerDroneCrate}: 3 x 6 crate slots at (8, 17), the identifier slot at (125, 53),
 * player inventory rows at y = 103/121/139 and the hotbar at y = 161 in the 176 x 185 GUI. Synced data:
 * type flag, mode flag, fill low/high words, fluid id and colour. Button 0 toggles type, button 1
 * toggles mode.
 */
public final class DroneCrateMenu extends AbstractContainerMenu {
    public static final int SLOT_IDENTIFIER = 18;
    public static final int BUTTON_TYPE = 0;
    public static final int BUTTON_MODE = 1;
    private final Container container;
    private final ContainerData data;

    public DroneCrateMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(DroneCrateEntity.SLOTS), new SimpleContainerData(DroneCrateEntity.DATA_COUNT));
    }

    public DroneCrateMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Crate2Registration.DRONE_MENU.get(), id);
        checkContainerSize(container, DroneCrateEntity.SLOTS);
        checkContainerDataCount(data, DroneCrateEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int row = 0; row < 3; row++) for (int col = 0; col < 6; col++)
            addSlot(new Slot(container, col + row * 6, 8 + col * 18, 17 + row * 18));
        addSlot(new Slot(container, SLOT_IDENTIFIER, 125, 53));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 161));
        addDataSlots(data);
    }

    public int itemType() { return data.get(DroneCrateEntity.DATA_TYPE); }
    public int sendingMode() { return data.get(DroneCrateEntity.DATA_MODE); }
    public int fill() {
        return (data.get(DroneCrateEntity.DATA_FILL_HIGH) << 16) | (data.get(DroneCrateEntity.DATA_FILL_LOW) & 0xFFFF);
    }
    public int capacity() { return DroneCrateEntity.CAPACITY; }
    public int fluidId() { return data.get(DroneCrateEntity.DATA_FLUID); }
    public int color() { return data.get(DroneCrateEntity.DATA_COLOR); }

    /** {@code TileEntityDroneCrate.receiveControl}: toggles type ("type") or mode ("mode"). */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (container instanceof DroneCrateEntity crate) {
            if (id == BUTTON_TYPE) {
                crate.toggleType();
                return true;
            }
            if (id == BUTTON_MODE) {
                crate.toggleMode();
                return true;
            }
        }
        return false;
    }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < DroneCrateEntity.SLOTS) {
            if (!moveItemStackTo(stack, DroneCrateEntity.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!moveItemStackTo(stack, SLOT_IDENTIFIER, SLOT_IDENTIFIER + 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 18, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
