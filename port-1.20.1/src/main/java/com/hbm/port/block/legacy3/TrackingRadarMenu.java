package com.hbm.port.block.legacy3;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerTrackingRadar}: one battery slot at (232,108), player inventory at (48,158). */
public class TrackingRadarMenu extends AbstractContainerMenu {
    @Nullable final TrackingRadarEntity radar;

    public TrackingRadarMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, cast(inventory.player.level().getBlockEntity(buf.readBlockPos())));
    }

    @Nullable
    private static TrackingRadarEntity cast(net.minecraft.world.level.block.entity.BlockEntity be) {
        return be instanceof TrackingRadarEntity radar ? radar : null;
    }

    public TrackingRadarMenu(int id, Inventory inventory, @Nullable TrackingRadarEntity radar) {
        super(Legacy3Registration.RADAR_MENU.get(), id);
        this.radar = radar;
        Container container = radar != null ? radar : new SimpleContainer(1);
        this.addSlot(new Slot(container, 0, 232, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return TrackingRadarEntity.isBatteryItem(stack); }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 48 + col * 18, 158 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 48 + col * 18, 216));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.radar == null) return false;
        return !this.radar.isRemoved() && player.distanceToSqr(this.radar.getBlockPos().getCenter()) <= 144D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index == 0) {
                if (!this.moveItemStackTo(stack, 1, 37, true)) return ItemStack.EMPTY;
            } else if (TrackingRadarEntity.isBatteryItem(stack)) {
                if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return result;
    }
}
