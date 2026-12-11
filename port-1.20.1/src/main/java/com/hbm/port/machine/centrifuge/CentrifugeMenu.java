package com.hbm.port.machine.centrifuge;

import com.hbm.port.machine.ShortSync;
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
 * Port of {@code ContainerCentrifuge} with the original coordinates. The battery slot and the
 * two upgrade slots reject everything because IBatteryItem and the machine upgrade system are
 * not ported; the original battery slot itself also only accepted IBatteryItem.
 */
public class CentrifugeMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CentrifugeMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(8), new SimpleContainerData(CentrifugeEntity.DATA_COUNT)); }

    public CentrifugeMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(CentrifugeRegistration.CENTRIFUGE_MENU.get(), id);
        checkContainerSize(container, 8);
        checkContainerDataCount(data, CentrifugeEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, CentrifugeEntity.SLOT_INPUT, 44, 57) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(CentrifugeEntity.SLOT_INPUT, stack); }
        });
        addSlot(new Slot(container, CentrifugeEntity.SLOT_BATTERY, 8, 57) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int i = 0; i < 4; i++) {
            addSlot(new Slot(container, CentrifugeEntity.SLOT_OUTPUT + i, 70 + i * 20, 57) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addSlot(new Slot(container, CentrifugeEntity.SLOT_UPGRADE, 156, 31) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, CentrifugeEntity.SLOT_UPGRADE + 1, 156, 49) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 11 + col * 18, 107 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 11 + col * 18, 165));
        addDataSlots(data);
    }

    /** Power is a long, so it is split into two 15-bit words by {@link ShortSync}. */
    public long power() { return ShortSync.join(data.get(0), data.get(1)); }
    public int progress() { return data.get(2); }
    public int maxProgress() { return Math.max(data.get(3), 1); }
    public long maxPower() { return CentrifugeEntity.MAX_POWER; }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** ContainerCentrifuge.transferStackInSlot: machine slots out, everything else into the input. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 8) {
            if (!moveItemStackTo(stack, 8, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (!moveItemStackTo(stack, CentrifugeEntity.SLOT_INPUT, CentrifugeEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
