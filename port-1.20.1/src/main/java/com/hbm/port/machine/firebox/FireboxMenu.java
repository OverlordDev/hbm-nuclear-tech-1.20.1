package com.hbm.port.machine.firebox;

import com.hbm.port.machine.ShortSync;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerFirebox}: slots, open/close counter and shift-click ranges. */
public class FireboxMenu extends AbstractContainerMenu {
    protected final Container container;
    private final ContainerData data;

    public FireboxMenu(int id, Inventory inventory) {
        this(FireboxRegistration.FIREBOX_MENU.get(), id, inventory, new SimpleContainer(2), new SimpleContainerData(11));
    }

    public FireboxMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(FireboxRegistration.FIREBOX_MENU.get(), id, inventory, container, data);
    }

    protected FireboxMenu(MenuType<?> type, int id, Inventory inventory, Container container, ContainerData data) {
        super(type, id);
        checkContainerSize(container, 2);
        checkContainerDataCount(data, 11);
        this.container = container;
        this.data = data;

        if (container instanceof FireboxEntity firebox) firebox.openInventory();

        addSlot(new Slot(container, FireboxEntity.SLOT_FUEL_A, 44, 27) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(FireboxEntity.SLOT_FUEL_A, stack); }
        });
        addSlot(new Slot(container, FireboxEntity.SLOT_FUEL_B, 62, 27) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(FireboxEntity.SLOT_FUEL_B, stack); }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 86 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 144));
        addDataSlots(data);
    }

    public int maxBurnTime() { return ShortSync.join(data.get(0), data.get(1)); }
    public int burnTime() { return ShortSync.join(data.get(2), data.get(3)); }
    public int burnHeat() { return data.get(4); }
    public int heat() { return ShortSync.join(data.get(5), data.get(6)); }
    public boolean wasOn() { return data.get(8) != 0; }
    public int maxHeat() { return ShortSync.join(data.get(9), data.get(10)); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public void removed(Player player) {
        super.removed(player);
        if (container instanceof FireboxEntity firebox) firebox.closeInventory();
    }

    /** Same ranges as ContainerFirebox.transferStackInSlot. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 2, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
