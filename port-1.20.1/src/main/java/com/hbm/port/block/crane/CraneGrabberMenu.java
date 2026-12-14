package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ContainerCraneGrabber}: 176 x 185, filters at (40, 17), upgrades at (121, 23) and
 * (121, 47), player inventory at (8, 103)/(8, 161).
 */
public class CraneGrabberMenu extends CraneMenu {
    private final Container container;
    private final ContainerData data;

    public CraneGrabberMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CraneGrabberEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneGrabberEntity.DATA_COUNT), null);
    }

    public CraneGrabberMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CraneGrabberEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneGrabberEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CraneGrabberMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CraneGrabberMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(CraneRegistration.CRANE_GRABBER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CraneGrabberEntity grabber) target = grabber;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CraneGrabberEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CraneGrabberEntity.DATA_COUNT);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(target, column + row * 3, 40 + column * 18, 17 + row * 18));
            }
        }
        addSlot(upgrade(target, CraneGrabberEntity.SLOT_STACK, 121, 23, CraneUpgradeItem.Kind.STACK));
        addSlot(upgrade(target, CraneGrabberEntity.SLOT_EJECTOR, 121, 47, CraneUpgradeItem.Kind.EJECTOR));
        playerInventory(inventory, 8, 103);
        addDataSlots(data);
    }

    public boolean whitelist() { return this.data.get(CraneGrabberEntity.DATA_WHITELIST) != 0; }

    @Override protected int filterSlots() { return CraneGrabberEntity.FILTER_SLOTS; }

    @Override protected void cycleFilter(int slot) {
        if (this.container instanceof CraneGrabberEntity grabber) grabber.nextMode(slot);
    }

    @Override protected void refreshPattern(int slot) {
        if (this.container instanceof CraneGrabberEntity grabber) grabber.initPattern(slot);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CraneGrabberEntity grabber) || id != 0) return false;
        grabber.isWhitelist = !grabber.isWhitelist;
        grabber.setChanged();
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CraneGrabberEntity grabber
                ? grabber.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CraneGrabberEntity.FILTER_SLOTS) return ItemStack.EMPTY;
        if (index < CraneGrabberEntity.INVENTORY_SIZE) {
            if (!moveItemStackTo(stack, CraneGrabberEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof CraneUpgradeItem item
                && item.kind() == CraneUpgradeItem.Kind.STACK) {
            if (!moveItemStackTo(stack, CraneGrabberEntity.SLOT_STACK, CraneGrabberEntity.SLOT_STACK + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof CraneUpgradeItem item
                && item.kind() == CraneUpgradeItem.Kind.EJECTOR) {
            if (!moveItemStackTo(stack, CraneGrabberEntity.SLOT_EJECTOR, CraneGrabberEntity.SLOT_EJECTOR + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
