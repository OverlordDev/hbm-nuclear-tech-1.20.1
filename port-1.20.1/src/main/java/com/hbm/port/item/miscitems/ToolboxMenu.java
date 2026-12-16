package com.hbm.port.item.miscitems;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerToolBox}: the 24 box slots over the player inventory, 176 x 211 GUI. */
public class ToolboxMenu extends AbstractContainerMenu {
    private final ToolboxInventory box;
    private final Player player;

    public ToolboxMenu(int id, Inventory inv, ToolboxInventory box) {
        super(MiscItemsRegistration.TOOLBOX_MENU.get(), id);
        this.box = box;
        this.player = inv.player;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 8; j++) {
                int index = j + i * 8;
                this.addSlot(new Slot(box, index, 17 + j * 18, 49 + i * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return box.canPlaceItem(index, stack);
                    }
                });
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new Slot(inv, j + i * 9 + 9, 8 + j * 18, 129 + i * 18));
            }
        }
        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(inv, i, 8 + i * 18, 187));
        }
    }

    public ToolboxMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, new ToolboxInventory(inv.player, handStack(inv.player, buf.readBoolean())));
    }

    private static ItemStack handStack(Player player, boolean offHand) {
        return offHand ? player.getOffhandItem() : player.getMainHandItem();
    }

    public ToolboxInventory inventory() { return this.box; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < ToolboxItem.BOX_SIZE) {
            if (!this.moveItemStackTo(stack, ToolboxItem.BOX_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, ToolboxItem.BOX_SIZE, false)) {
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
        if (slotId == player.getInventory().selected + 51) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.box.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.box.stopOpen(player);
    }
}
