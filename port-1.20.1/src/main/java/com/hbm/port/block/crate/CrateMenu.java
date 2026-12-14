package com.hbm.port.block.crate;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

final class CrateMenu extends AbstractContainerMenu {
    final int size;
    private final Container crate;
    private final int held;

    static void open(Player player, Container crate, Component title, int held) {
        if (player instanceof ServerPlayer server) {
            NetworkHooks.openScreen(server, new SimpleMenuProvider((id, inv, user) -> new CrateMenu(id, inv, crate, held), title),
                    data -> data.writeInt(crate.getContainerSize()).writeInt(held));
        }
    }

    CrateMenu(int id, Inventory player, FriendlyByteBuf data) {
        this(id, player, new SimpleContainer(data.readInt()), data.readInt());
    }

    CrateMenu(int id, Inventory player, Container crate, int held) {
        super(CrateRegistration.MENU.get(), id);
        this.crate = crate;
        this.held = held;
        size = crate.getContainerSize();
        crate.startOpen(player.player);
        int columns = size == 104 ? 13 : 9;
        for (int i = 0; i < size; i++) addSlot(new Slot(crate, i, 8 + i % columns * 18, 18 + i / columns * 18));
        for (int i = 0; i < 36; i++) {
            int slot = (i + 9) % 36;
            int x = (size == 104 ? 44 : 8) + i % 9 * 18;
            int y = (size == 104 ? 174 : 104) + (i < 27 ? i / 9 * 18 : 58);
            addSlot(slot == held ? new Slot(player, slot, x, y) {
                @Override public boolean mayPickup(Player user) { return false; }
                @Override public boolean mayPlace(ItemStack item) { return false; }
            } : new Slot(player, slot, x, y));
        }
    }

    @Override public boolean stillValid(Player player) { return crate.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); crate.stopOpen(player); }

    @Override
    public void clicked(int index, int button, ClickType type, Player player) {
        if (held >= 0 && ((type == ClickType.SWAP && button == held) || (held < 9 && index == size + 27 + held))) return;
        super.clicked(index, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < size ? !moveItemStackTo(stack, size, slots.size(), true) : !moveItemStackTo(stack, 0, size, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
