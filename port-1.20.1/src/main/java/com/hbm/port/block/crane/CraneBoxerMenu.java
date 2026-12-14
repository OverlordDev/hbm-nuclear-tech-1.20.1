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
 * Port of {@code ContainerCraneBoxer}: 21 slots in a 7 x 3 grid at (8, 17), player inventory at
 * (8, 103)/(8, 161). The (151, 34) button cycles the four modes.
 */
public class CraneBoxerMenu extends CraneMenu {
    private final Container container;
    private final ContainerData data;

    public CraneBoxerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CraneBoxerEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneBoxerEntity.DATA_COUNT), null);
    }

    public CraneBoxerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CraneBoxerEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneBoxerEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CraneBoxerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CraneBoxerMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(CraneRegistration.CRANE_BOXER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CraneBoxerEntity boxer) target = boxer;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CraneBoxerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CraneBoxerEntity.DATA_COUNT);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 7; column++) {
                addSlot(new Slot(target, column + row * 7, 8 + column * 18, 17 + row * 18));
            }
        }
        playerInventory(inventory, 8, 103);
        addDataSlots(data);
    }

    public int mode() { return this.data.get(CraneBoxerEntity.DATA_MODE); }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CraneBoxerEntity boxer) || id != 0) return false;
        boxer.cycleMode();
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CraneBoxerEntity boxer
                ? boxer.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CraneBoxerEntity.INVENTORY_SIZE) {
            if (!moveItemStackTo(stack, CraneBoxerEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, CraneBoxerEntity.INVENTORY_SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
