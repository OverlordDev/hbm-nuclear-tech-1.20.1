package com.hbm.port.item.ammobag;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * {@code ContainerAmmoBag} (2 x 4 slots at 53,18 over a 168 high panel) and {@code ContainerCasingBag} (3 x 5 slots at
 * 44,18 over a 186 high panel). The bag that is open cannot be moved around.
 */
public class BagMenu extends AbstractContainerMenu {
    public final BagInventory bag;
    public final boolean ammo;
    private final int bagSlots;

    public BagMenu(MenuType<?> type, int id, Inventory inv, BagInventory bag, boolean ammo) {
        super(type, id);
        this.bag = bag;
        this.ammo = ammo;
        this.bagSlots = bag.getContainerSize();
        int rows = ammo ? 2 : 3;
        int cols = ammo ? 4 : 5;
        int x0 = ammo ? 53 : 44;
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                int index = j + i * cols;
                this.addSlot(new Slot(bag, index, x0 + j * 18, 18 + i * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return bag.canPlaceItem(index, stack); }
                });
            }
        }
        int invY = ammo ? 82 : 100;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 9; j++) this.addSlot(new Slot(inv, j + i * 9 + 9, 8 + j * 18, invY + i * 18));
        for (int i = 0; i < 9; i++) this.addSlot(new Slot(inv, i, 8 + i * 18, invY + 58));
    }

    public static BagMenu ammoFromNetwork(MenuType<?> type, int id, Inventory inv, FriendlyByteBuf buf) {
        ItemStack held = buf.readBoolean() ? inv.player.getOffhandItem() : inv.player.getMainHandItem();
        return new BagMenu(type, id, inv, AmmoBags.ammo(held), true);
    }

    public static BagMenu casingFromNetwork(MenuType<?> type, int id, Inventory inv, FriendlyByteBuf buf) {
        ItemStack held = buf.readBoolean() ? inv.player.getOffhandItem() : inv.player.getMainHandItem();
        return new BagMenu(type, id, inv, new BagInventory(held, AmmoBags.CASING_SIZE, s -> false), false);
    }

    public int imageHeight() { return this.ammo ? 168 : 186; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < this.bagSlots) {
            if (!this.moveItemStackTo(stack, this.bagSlots, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, this.bagSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && button == player.getInventory().selected) return;
        if (slotId == player.getInventory().selected + 27 + this.bagSlots) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override public boolean stillValid(Player player) { return this.bag.stillValid(player); }
}
