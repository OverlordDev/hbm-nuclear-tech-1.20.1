package com.hbm.port.block.pneumatic;

import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class PneumaticMenu extends AbstractContainerMenu {
    final Kind kind;
    final SimpleContainerData data = new SimpleContainerData(30);
    final Map<Integer, TerminalSync.Entry> entries = new LinkedHashMap<>();
    final Map<PneumaticNetwork.Key, Integer> ids = new LinkedHashMap<>();
    int revision;
    private final Inventory inv;
    private final PneumaticEntity be;
    private final int size;

    PneumaticMenu(int id, Inventory inv, FriendlyByteBuf buf) { this(id, inv, buf.readEnum(Kind.class), null); }
    PneumaticMenu(int id, Inventory inv, PneumaticEntity be) { this(id, inv, be.kind, be); }
    private PneumaticMenu(int id, Inventory inv, Kind kind, PneumaticEntity be) {
        super(PneumaticRegistration.MENU.get(), id);
        this.kind = kind;
        this.inv = inv;
        this.be = be;
        size = kind == Kind.ACCESS ? 48 : kind.slots;
        SimpleContainer items = be == null || kind == Kind.ACCESS ? new SimpleContainer(size) : be.items;
        int columns = switch (kind) {
            case ACCESS -> 8;
            case TUBE, PAINT -> 5;
            case MONO -> 1;
            case CLUTTER -> 9;
            default -> 3;
        };
        for (int i = 0; i < size; i++) {
            int x = switch (kind) {
                case ACCESS -> 42;
                case TUBE, PAINT -> 35;
                case IMPORTER -> 62;
                case EXPORTER -> i < 9 ? 17 : 80;
                default -> 8;
            };
            int row = (kind == Kind.EXPORTER ? i % 9 : i) / columns;
            addSlot(new Slot(items, i, x + i % columns * 18, 17 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return kind == Kind.CLUTTER || kind == Kind.IMPORTER; }
                @Override public boolean mayPickup(Player player) { return !ghost(getContainerSlot()); }
            });
        }
        int y = switch (kind) {
            case ACCESS -> 169;
            case MONO -> 99;
            case CLUTTER -> 153;
            default -> 103;
        };
        int x = kind == Kind.ACCESS ? 42 : 8;
        for (int i = 0; i < 36; i++) addSlot(new Slot(inv, (i + 9) % 36, x + i % 9 * 18, y + (i < 27 ? i / 9 * 18 : 58)));
        updateData();
        addDataSlots(data);
    }
    private boolean ghost(int i) { return kind.tube() || kind == Kind.ACCESS || kind == Kind.MONO || kind == Kind.EXPORTER && i < 9; }
    private void updateData() {
        if (be == null) return;
        data.set(0, be.air.getFill());
        data.set(1, be.air.getPressure());
        data.set(2, be.input == null ? 0 : 1);
        data.set(3, be.whitelist ? 1 : 0);
        data.set(4, be.redstone ? 1 : 0);
        data.set(5, be.sendOrder);
        data.set(6, be.receiveOrder);
        data.set(7, be.continuous ? 1 : 0);
        data.set(8, be.requestMode);
        for (int i = 0; i < 3; i++) {
            data.set(9 + i, be.amounts[i] & 65535);
            data.set(12 + i, be.amounts[i] >>> 16);
        }
        if (kind.tube()) for (int i = 0; i < 15; i++) data.set(15 + i, be.patterns[i]);
        if (kind == Kind.EXPORTER) data.set(29, be.rorConfiguredMode ? 1 : 0);
    }
    int amount(int i) { return (data.get(9 + i) & 65535) | data.get(12 + i) << 16; }
    @Override public void broadcastChanges() {
        updateData();
        if (be != null && kind == Kind.ACCESS && inv.player instanceof ServerPlayer player) {
            TerminalSync.update(this, player, new PneumaticNetwork(be).listing());
        }
        super.broadcastChanges();
    }
    @Override public boolean stillValid(Player player) {
        int range = kind == Kind.ACCESS ? 15 : 12;
        return be == null || !be.isRemoved() && be.getLevel() == player.level() && be.getBlockPos().distToCenterSqr(player.position()) <= range * range;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (be == null || !stillValid(player)) return false;
        if (button == 0 && (kind.storage() || be.input != null)) be.air.withPressure(be.air.getPressure() % 5 + 1);
        else if (button == 1 && kind.tube()) be.whitelist = !be.whitelist;
        else if (button == 2 && be.input != null) be.redstone = !be.redstone;
        else if (button == 3 && be.input != null) be.sendOrder = (be.sendOrder + 1) % 3;
        else if (button == 4 && be.input != null) be.receiveOrder ^= 1;
        else if (button == 5 && kind == Kind.EXPORTER) be.continuous = !be.continuous;
        else if (button == 6 && kind == Kind.EXPORTER) be.requestMode = (be.requestMode + 1) % 3;
        else if (button == 7 && kind == Kind.EXPORTER) be.rorConfiguredMode = !be.rorConfiguredMode;
        else return false;
        be.setChanged();
        broadcastChanges();
        return true;
    }
    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (kind == Kind.ACCESS && type == ClickType.PICKUP_ALL) return;
        if (slot >= 0 && slot < size && ghost(slot)) {
            if (kind == Kind.ACCESS || be == null || type != ClickType.PICKUP) return;
            if (kind.tube() && button == 1 && !be.items.getItem(slot).isEmpty()) be.pattern(slot, true);
            else {
                be.items.setItem(slot, kind == Kind.EXPORTER ? getCarried().copy() : getCarried().copyWithCount(1));
                if (kind.tube()) be.pattern(slot, false);
            }
            be.setChanged();
            return;
        }
        super.clicked(slot, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || index < size && ghost(index)) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack before = stack.copy();
        if (kind == Kind.ACCESS) {
            if (be != null) slot.remove(new PneumaticNetwork(be).deposit(stack, stack.getCount()));
            return ItemStack.EMPTY;
        }
        if (index < size) {
            if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
        } else if (kind != Kind.CLUTTER && kind != Kind.IMPORTER || !moveItemStackTo(stack, 0, size, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        slot.setChanged();
        return before;
    }

    void terminalClick(int index, int action) {
        if (kind != Kind.ACCESS || be == null || action < 0 || action > 2) return;
        TerminalSync.Entry entry = entries.get(index);
        ItemStack key = entry == null ? ItemStack.EMPTY : entry.stack();
        ItemStack held = getCarried();
        PneumaticNetwork net = new PneumaticNetwork(be);
        if (action == 2 && !key.isEmpty()) {
            int space = 0;
            for (ItemStack existing : inv.items) {
                if (existing.isEmpty()) { space = key.getMaxStackSize(); break; }
                if (ItemStack.isSameItemSameTags(key, existing)) space += key.getMaxStackSize() - existing.getCount();
            }
            int moved = net.withdraw(key, Math.min(space, key.getMaxStackSize()));
            if (moved > 0) inv.placeItemBackInInventory(key.copyWithCount(moved));
        } else if (action != 2 && !held.isEmpty() && !ItemStack.isSameItemSameTags(key, held)) {
            int moved = net.deposit(held, action == 1 ? 1 : held.getCount());
            setCarried(held.copyWithCount(held.getCount() - moved));
        } else if (action != 2 && !key.isEmpty()) {
            int space = key.getMaxStackSize() - held.getCount();
            int moved = net.withdraw(key, action == 1 ? Math.min(1, space) : space);
            if (moved > 0) setCarried(key.copyWithCount(held.getCount() + moved));
        }
        broadcastChanges();
    }
}
