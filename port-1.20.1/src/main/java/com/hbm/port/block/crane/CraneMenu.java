package com.hbm.port.block.crane;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Shared layout of the six crane GUIs. The filter slots are plain slots that can be right-clicked
 * to cycle the {@link CranePatternMatcher} mode, which is the port of the original
 * {@code ContainerBase.slotClick} override.
 */
public abstract class CraneMenu extends AbstractContainerMenu {
    protected CraneMenu(MenuType<?> type, int id) { super(type, id); }

    protected void playerInventory(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, x + column * 18, y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, x + column * 18, y + 54));
    }

    protected static Slot filtered(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
        };
    }

    protected static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    protected static Slot upgrade(Container container, int slot, int x, int y, CraneUpgradeItem.Kind kind) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return CraneUpgradeItem.tierOf(stack.getItem(), kind) >= 0;
            }
        };
    }

    /** Number of leading filter slots in this menu. */
    protected int filterSlots() { return 0; }

    /** {@code nextMode} for one filter slot. */
    protected void cycleFilter(int slot) { }

    /** {@code initPatternStandard}/{@code initPatternSmart} after the slot content changed. */
    protected void refreshPattern(int slot) { }

    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        if (button == 1 && type == ClickType.PICKUP && slotId >= 0 && slotId < filterSlots()
                && this.slots.get(slotId).hasItem()) {
            cycleFilter(slotId);
            return;
        }
        super.clicked(slotId, button, type, player);
        if (slotId >= 0 && slotId < filterSlots()) refreshPattern(slotId);
    }
}
