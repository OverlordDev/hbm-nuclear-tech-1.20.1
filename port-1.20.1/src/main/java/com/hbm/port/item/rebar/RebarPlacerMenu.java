package com.hbm.port.item.rebar;

import com.hbm.port.item.ammobag.BagInventory;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * {@code ContainerRebar}: the pattern slot at 53,36 only ever copies the stack on the cursor (one of it), it never
 * takes the item and cannot be emptied by taking. Inventory at y 100 and hotbar at 158, panel 182 high.
 */
public class RebarPlacerMenu extends AbstractContainerMenu {
    public final BagInventory box;

    public RebarPlacerMenu(MenuType<?> type, int id, Inventory inv, BagInventory box) {
        super(type, id);
        this.box = box;
        this.addSlot(new Slot(box, 0, 53, 36) {
            @Override public boolean mayPickup(Player player) { return false; }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int i = 0; i < 3; i++) for (int j = 0; j < 9; j++) this.addSlot(new Slot(inv, j + i * 9 + 9, 8 + j * 18, 100 + i * 18));
        for (int i = 0; i < 9; i++) this.addSlot(new Slot(inv, i, 8 + i * 18, 158));
    }

    public static RebarPlacerMenu fromNetwork(MenuType<?> type, int id, Inventory inv, FriendlyByteBuf buf) {
        ItemStack held = buf.readBoolean() ? inv.player.getOffhandItem() : inv.player.getMainHandItem();
        return new RebarPlacerMenu(type, id, inv, RebarPlacerItem.slot(held));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && button == player.getInventory().selected) return;
        if (slotId == player.getInventory().selected + 28) return;
        if (slotId != 0) {
            if (clickType == ClickType.QUICK_MOVE) return;
            super.clicked(slotId, button, clickType, player);
            return;
        }
        ItemStack held = this.getCarried();
        ItemStack copy = held.copy();
        if (!copy.isEmpty()) copy.setCount(1);
        this.box.setItem(0, copy);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return true; }
}
