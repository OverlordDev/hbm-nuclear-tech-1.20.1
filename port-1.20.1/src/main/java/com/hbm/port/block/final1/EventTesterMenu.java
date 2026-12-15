package com.hbm.port.block.final1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code TestEventTester.ContainerTestStorage}: six rows of eight storage slots at
 * the original coordinates, a scroll refresh on slot {@code -666} ({@link #SLOT_CLICK_ID_REFRESH}),
 * and no shift-click transfer. 50 rows total, six visible, scroll clamped to 43.
 */
public class EventTesterMenu extends AbstractContainerMenu {
    public static final int SLOT_CLICK_ID_REFRESH = -666;
    static final int SCROLL_BOUNDS = 50 - 7;
    int scrollIndex;

    EventTesterMenu(int id, Inventory inventory, EventTesterBlockEntity tile) {
        super(Final1Registration.EVENT_MENU.get(), id);
        setupWithScroll(tile, inventory, 0);
    }

    EventTesterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, (EventTesterBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    void setupWithScroll(EventTesterBlockEntity tile, Inventory inventory, int rowOffset) {
        this.slots.clear();
        int offset = EventTesterBlockEntity.clampScroll(rowOffset);
        this.scrollIndex = offset;
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 8; col++) {
                int index = col + (row + offset) * 8;
                if (index >= tile.getContainerSize()) continue;
                addSlot(new Slot(tile, index, 8 + col * 18, 18 + row * 18));
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                addSlot(new Slot(inventory, j + i * 9 + 9, 8 + j * 18, 140 + i * 18));
            }
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 198));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == SLOT_CLICK_ID_REFRESH && !slots.isEmpty()
                && slots.get(0).container instanceof EventTesterBlockEntity tile) {
            setupWithScroll(tile, player.getInventory(), button);
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return slots.isEmpty() || slots.get(0).container.stillValid(player);
    }
}
