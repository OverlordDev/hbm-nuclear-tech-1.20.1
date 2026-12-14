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
 * Port of {@code ContainerCraneInserter}: 21 buffer slots in a 7 x 3 grid at (8, 17) and the
 * original player inventory at (8, 103)/(8, 161). The 18 x 18 button at (151, 34) toggles
 * {@code destroyer}.
 */
public class CraneInserterMenu extends CraneMenu {
    private final Container container;
    private final ContainerData data;

    public CraneInserterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CraneInserterEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneInserterEntity.DATA_COUNT), null);
    }

    public CraneInserterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CraneInserterEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneInserterEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CraneInserterMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CraneInserterMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(CraneRegistration.CRANE_INSERTER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CraneInserterEntity inserter) target = inserter;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CraneInserterEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CraneInserterEntity.DATA_COUNT);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 7; column++) {
                addSlot(new Slot(target, column + row * 7, 8 + column * 18, 17 + row * 18));
            }
        }
        playerInventory(inventory, 8, 103);
        addDataSlots(data);
    }

    public boolean destroyer() { return this.data.get(CraneInserterEntity.DATA_DESTROYER) != 0; }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CraneInserterEntity inserter) || id != 0) return false;
        inserter.destroyer = !inserter.destroyer;
        inserter.setChanged();
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CraneInserterEntity inserter
                ? inserter.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CraneInserterEntity.INVENTORY_SIZE) {
            if (!moveItemStackTo(stack, CraneInserterEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, CraneInserterEntity.INVENTORY_SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
