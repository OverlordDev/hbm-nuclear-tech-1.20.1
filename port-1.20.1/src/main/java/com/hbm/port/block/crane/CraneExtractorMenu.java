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
 * Port of {@code ContainerCraneExtractor}: 212 x 185, the nine filters at (71, 17), the buffer at
 * (8, 17), the two upgrades at (152, 23) and (152, 47), player inventory at (26, 103) and (26, 161).
 */
public class CraneExtractorMenu extends CraneMenu {
    private final Container container;
    private final ContainerData data;

    public CraneExtractorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CraneExtractorEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneExtractorEntity.DATA_COUNT), null);
    }

    public CraneExtractorMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CraneExtractorEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneExtractorEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CraneExtractorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CraneExtractorMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(CraneRegistration.CRANE_EXTRACTOR_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CraneExtractorEntity extractor) target = extractor;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CraneExtractorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CraneExtractorEntity.DATA_COUNT);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(target, column + row * 3, 71 + column * 18, 17 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(filtered(target, CraneExtractorEntity.BUFFER_START + column + row * 3, 8 + column * 18, 17 + row * 18));
            }
        }
        addSlot(upgrade(target, CraneExtractorEntity.SLOT_STACK, 152, 23, CraneUpgradeItem.Kind.STACK));
        addSlot(upgrade(target, CraneExtractorEntity.SLOT_EJECTOR, 152, 47, CraneUpgradeItem.Kind.EJECTOR));
        playerInventory(inventory, 26, 103);
        addDataSlots(data);
    }

    public boolean whitelist() { return this.data.get(CraneExtractorEntity.DATA_WHITELIST) != 0; }
    public boolean maxEject() { return this.data.get(CraneExtractorEntity.DATA_MAX_EJECT) != 0; }

    @Override protected int filterSlots() { return CraneExtractorEntity.FILTER_SLOTS; }

    @Override protected void cycleFilter(int slot) {
        if (this.container instanceof CraneExtractorEntity extractor) extractor.nextMode(slot);
    }

    @Override protected void refreshPattern(int slot) {
        if (this.container instanceof CraneExtractorEntity extractor) extractor.initPattern(slot);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CraneExtractorEntity extractor)) return false;
        if (id == 0) extractor.isWhitelist = !extractor.isWhitelist;
        else if (id == 1) extractor.maxEject = !extractor.maxEject;
        else return false;
        extractor.setChanged();
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CraneExtractorEntity extractor
                ? extractor.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CraneExtractorEntity.FILTER_SLOTS) return ItemStack.EMPTY;
        if (index < CraneExtractorEntity.INVENTORY_SIZE) {
            if (!moveItemStackTo(stack, CraneExtractorEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof CraneUpgradeItem item
                && item.kind() == CraneUpgradeItem.Kind.STACK) {
            if (!moveItemStackTo(stack, CraneExtractorEntity.SLOT_STACK, CraneExtractorEntity.SLOT_STACK + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof CraneUpgradeItem item
                && item.kind() == CraneUpgradeItem.Kind.EJECTOR) {
            if (!moveItemStackTo(stack, CraneExtractorEntity.SLOT_EJECTOR, CraneExtractorEntity.SLOT_EJECTOR + 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, CraneExtractorEntity.BUFFER_START, CraneExtractorEntity.BUFFER_END, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
