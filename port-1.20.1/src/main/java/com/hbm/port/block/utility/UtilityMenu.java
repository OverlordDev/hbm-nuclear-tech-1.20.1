package com.hbm.port.block.utility;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class UtilityMenu extends AbstractContainerMenu {
    final UtilityEntity tile;
    final int width, height, count;
    final String texture;
    private final ContainerData data;

    UtilityMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, buf.readBoolean() ? new SteelCrateItem.Held(inv.player, buf.readEnum(net.minecraft.world.InteractionHand.class))
                : (UtilityEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    UtilityMenu(int id, Inventory inv, UtilityEntity tile) {
        super(UtilityRegistration.MENU.get(), id);
        this.tile = tile;
        width = tile instanceof DerrickEntity ? 184 : 176;
        int[][] coords;
        switch (tile.id) {
            case "crate_steel" -> {
                texture = "storage/gui_crate_steel";
                height = 222;
                coords = new int[54][];
                for (int i = 0; i < 54; i++) coords[i] = new int[]{8 + 18 * (i % 9), 18 + 18 * (i / 9)};
            }
            case "machine_well" -> {
                texture = "machine/gui_well";
                height = 190;
                coords = new int[][]{{8,58},{94,22},{94,58},{130,22},{130,58},{156,36},{156,54}};
            }
            case "heater_oilburner" -> {
                texture = "machine/gui_oilburner";
                height = 203;
                coords = new int[][]{{26,17},{26,53},{44,71},{80,73}};
            }
            case "machine_waste_drum" -> {
                texture = "gui_waste_drum";
                height = 189;
                coords = new int[][]{{71,21},{89,21},{53,39},{71,39},{89,39},{107,39},
                        {53,57},{71,57},{89,57},{107,57},{71,75},{89,75}};
            }
            default -> {
                texture = "storage/gui_mass_storage";
                height = 221;
                coords = new int[][]{{61,17},{61,53},{61,89}};
            }
        }
        count = coords.length;
        for (int i = 0; i < count; i++) {
            addSlot(new Slot(tile, i, coords[i][0], coords[i][1]) {
                @Override public boolean mayPlace(ItemStack stack) { return tile.canPlaceItem(getContainerSlot(), stack); }
                @Override public boolean mayPickup(Player player) { return tile.capacity == 0 || getContainerSlot() != 1; }
            });
        }
        for (int i = 0; i < 36; i++) {
            addSlot(new Slot(inv, (i + 9) % 36, (width - 160) / 2 + i % 9 * 18, height - 82 + (i < 27 ? i / 9 * 18 : 58)) {
                private boolean locked() { return tile instanceof SteelCrateItem.Held held && held.lockedSlot == getContainerSlot(); }
                @Override public boolean mayPickup(Player player) { return !locked(); }
                @Override public boolean mayPlace(ItemStack stack) { return !locked(); }
            });
        }
        boolean client = inv.player.level().isClientSide;
        if (!client) tile.startOpen(inv.player);
        data = client ? new SimpleContainerData(12) : new ContainerData() {
            @Override public int get(int i) { return value(i / 2) >>> (16 * (i % 2)) & 65535; }
            @Override public int getCount() { return 12; }
            @Override public void set(int i, int v) { }
        };
        addDataSlots(data);
    }

    private int value(int i) {
        if (tile instanceof DerrickEntity w) return switch (i) {
            case 0 -> (int) w.getPower(); case 1 -> w.oil.getFill(); case 2 -> w.gas.getFill(); default -> w.indicator;
        };
        if (tile instanceof HeaterEntity.Burner b) return switch (i) {
            case 0 -> b.heat; case 1 -> b.tank.getFill(); case 2 -> b.tank.getTankType().getId();
            case 3 -> b.setting; case 4 -> b.multiplier(); default -> b.on ? 1 : 0;
        };
        return i == 0 ? tile.stock : tile.output ? 1 : 0;
    }
    int read(int i) { return (data.get(2 * i) & 65535) | (data.get(2 * i + 1) << 16); }
    @Override public boolean stillValid(Player player) { return tile.stillValid(player); }
    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) tile.stopOpen(player);
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player)) return false;
        if (tile.capacity > 0) {
            if (button == 0) tile.output = !tile.output;
            else if (button == 1 || button == 2) tile.provide(button == 2);
            else return false;
        } else if (tile instanceof HeaterEntity.Burner b) {
            if (button == 0) b.on = !b.on;
            else if (button > 0 && button <= 10 * b.multiplier()) b.setting = button;
            else return false;
        } else return false;
        tile.setChanged();
        return true;
    }
    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (tile instanceof SteelCrateItem.Held held && type == ClickType.SWAP && button == held.lockedSlot) return;
        if (tile.capacity > 0 && index == 1) {
            if (type == ClickType.PICKUP && read(0) == 0) tile.setItem(1, getCarried().copyWithCount(1));
            return;
        }
        super.clicked(index, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < count ? !moveItemStackTo(stack, count, slots.size(), true) : !moveItemStackTo(stack, 0, count, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
