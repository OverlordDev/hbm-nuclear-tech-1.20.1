package com.hbm.port.block.drone;

import com.hbm.port.block.crane.CranePatternMatcher;
import com.hbm.port.block.drone.DroneRegistration.Role;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class DroneMenu extends AbstractContainerMenu {
    final Role role;
    private final Container tile;
    private final int firstStock;
    private final int[] modes = new int[9];

    DroneMenu(int id, Inventory inv, Role role) {
        this(id, inv, role, new SimpleContainer(role == Role.REQUESTER ? 18 : 9));
    }

    DroneMenu(int id, Inventory inv, Role role, Container tile) {
        super(role.menu.get(), id);
        this.role = role;
        this.tile = tile;
        firstStock = tile.getContainerSize() - 9;
        for (int i = 0; i < firstStock; i++) {
            int index = i;
            addSlot(new Slot(tile, i, 98 + 18 * (i % 3), 17 + 18 * (i / 3)) {
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public int getMaxStackSize() { return 1; }
            });
            addDataSlot(new DataSlot() {
                @Override public int get() {
                    if (!(tile instanceof DockEntity dock)) return modes[index];
                    String mode = dock.matcher.mode(index);
                    if (mode == null) return 0;
                    if (mode.equals("exact")) return 1;
                    if (mode.equals("wildcard")) return 2;
                    return 3 + CranePatternMatcher.tagNames(tile.getItem(index)).indexOf(mode);
                }
                @Override public void set(int value) { modes[index] = value; }
            });
        }
        int x = firstStock == 0 ? 62 : 26;
        for (int i = 0; i < 9; i++) addSlot(new Slot(tile, firstStock + i, x + 18 * (i % 3), 17 + 18 * (i / 3)) {
            @Override public boolean mayPlace(ItemStack stack) { return true; }
        });
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, 8 + 18 * (i % 9), 103 + 18 * (i / 9)));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + 18 * i, 161));
    }

    String mode(int index) {
        if (tile instanceof DockEntity dock) return dock.matcher.mode(index);
        int value = modes[index];
        if (value == 1) return "exact";
        if (value == 2) return "wildcard";
        List<String> tags = CranePatternMatcher.tagNames(tile.getItem(index));
        return value >= 3 && value - 3 < tags.size() ? tags.get(value - 3) : null;
    }

    @Override public boolean stillValid(Player player) { return tile.stillValid(player); }

    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (index < 0 || index >= firstStock) {
            super.clicked(index, button, type, player);
            return;
        }
        if (button == 1 && type == ClickType.PICKUP && getSlot(index).hasItem()) {
            if (tile instanceof DockEntity dock) dock.matcher.nextMode(tile.getItem(index), index);
        } else {
            tile.setItem(index, getCarried().copyWithCount(1));
            if (tile instanceof DockEntity dock) dock.matcher.initPatternStandard(tile.getItem(index), index);
        }
        tile.setChanged();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < firstStock) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int size = tile.getContainerSize();
        if (stack.isEmpty() || !(index < size ? moveItemStackTo(stack, size, slots.size(), true)
                : moveItemStackTo(stack, firstStock, size, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
