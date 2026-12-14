package com.hbm.port.block.pa;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.block.pa.PARegistration.Kind;
import com.hbm.port.block.pa.Particle.PAState;
import com.hbm.port.item.battery.ItemBatteryCreative;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class PAMenu extends AbstractContainerMenu {
    final PAEntity tile;
    final int energyX, tankX;

    PAMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (PAEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    PAMenu(int id, Inventory inv, PAEntity tile) {
        super(PARegistration.MENU.get(), id);
        this.tile = tile;
        energyX = tile.kind == Kind.RFC ? 53 : tile.kind == Kind.QUADRUPOLE ? 26 : 8;
        tankX = tile.kind == Kind.RFC ? 89 : tile.kind == Kind.QUADRUPOLE ? 116 : 134;
        addSlot(new Slot(tile, 0, energyX, 72));
        if (tile.kind.slots == 5) {
            int y = tile.kind == Kind.SOURCE ? 16 : 18;
            for (int i = 0; i < 2; i++) addSlot(new Slot(tile, i + 1, 62 + 18 * i, y));
            for (int i = 0; i < 2; i++) addSlot(new Slot(tile, i + 3, 62 + 18 * i, y + 27) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        } else if (tile.kind == Kind.DIPOLE) addSlot(new Slot(tile, 1, 89, 26));
        else if (tile.kind == Kind.QUADRUPOLE) addSlot(new Slot(tile, 1, 71, 36));
        for (int i = 0; i < 27; i++) addSlot(new Slot(inv, i + 9, 8 + i % 9 * 18, 122 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 180));
        addDataSlots(new ContainerData() {
            @Override public int getCount() { return 13; }
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> (int) tile.power & 65535;
                    case 1 -> (int) (tile.power >> 16);
                    case 2, 3 -> tile.coolantTanks[i - 2].getFill();
                    case 4 -> (int) (tile.temperature * 2);
                    case 5 -> tile.state.ordinal();
                    case 6 -> tile.lastSpeed & 65535;
                    case 7 -> tile.lastSpeed >> 16;
                    case 8 -> tile.dirLower;
                    case 9 -> tile.dirUpper;
                    case 10 -> tile.dirRedstone;
                    case 11 -> tile.threshold & 65535;
                    default -> tile.threshold >> 16;
                };
            }
            @Override public void set(int i, int value) {
                int v = value & 65535;
                switch (i) {
                    case 0 -> tile.power = tile.power & ~65535L | v;
                    case 1 -> tile.power = tile.power & 65535L | (long) v << 16;
                    case 2, 3 -> tile.coolantTanks[i - 2].setFill(v);
                    case 4 -> tile.temperature = v / 2F;
                    case 5 -> tile.state = PAState.values()[v];
                    case 6 -> tile.lastSpeed = tile.lastSpeed & ~65535 | v;
                    case 7 -> tile.lastSpeed = tile.lastSpeed & 65535 | v << 16;
                    case 8 -> tile.dirLower = v;
                    case 9 -> tile.dirUpper = v;
                    case 10 -> tile.dirRedstone = v;
                    case 11 -> tile.threshold = tile.threshold & ~65535 | v;
                    case 12 -> tile.threshold = tile.threshold & 65535 | v << 16;
                }
            }
        });
    }

    @Override public boolean stillValid(Player player) { return tile.stillValid(player); }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player)) return false;
        if (tile.kind == Kind.SOURCE && button == 0) {
            tile.particle = null;
            tile.state = PAState.IDLE;
        } else if (tile.kind == Kind.DIPOLE) {
            if (button == 0) tile.dirLower = (tile.dirLower + 1) % 4;
            else if (button == 1) tile.dirUpper = (tile.dirUpper + 1) % 4;
            else if (button == 2) tile.dirRedstone = (tile.dirRedstone + 1) % 4;
            else if (button == 3) tile.threshold /= 10;
            else if (button >= 4 && button <= 13) tile.threshold = (int) Math.min(999_999_999L, tile.threshold * 10L + button - 4);
            else return false;
        } else return false;
        tile.setChanged();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem(), before = stack.copy();
        int size = tile.kind.slots;
        if (index < size) {
            if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
        } else if (size == 1 || stack.getItem() instanceof IBatteryItem || stack.getItem() instanceof ItemBatteryCreative) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 1, Math.min(3, size), false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
