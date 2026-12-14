package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ContainerCraneUnboxer}: 21 buffer slots in a 7 x 3 grid at (8, 17), the two
 * upgrades at (152, 23) and (152, 47), player inventory at (8, 103)/(8, 161).
 */
public class CraneUnboxerMenu extends CraneMenu {
    private final Container container;

    public CraneUnboxerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CraneUnboxerEntity.INVENTORY_SIZE), null);
    }

    public CraneUnboxerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CraneUnboxerEntity.INVENTORY_SIZE), buffer.readBlockPos());
    }

    public CraneUnboxerMenu(int id, Inventory inventory, Container container) {
        this(id, inventory, container, null);
    }

    private CraneUnboxerMenu(int id, Inventory inventory, Container fallback, @Nullable BlockPos pos) {
        super(CraneRegistration.CRANE_UNBOXER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CraneUnboxerEntity unboxer) target = unboxer;
        }
        this.container = target;
        checkContainerSize(target, CraneUnboxerEntity.INVENTORY_SIZE);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 7; column++) {
                addSlot(new Slot(target, column + row * 7, 8 + column * 18, 17 + row * 18));
            }
        }
        addSlot(upgrade(target, CraneUnboxerEntity.SLOT_STACK, 152, 23, CraneUpgradeItem.Kind.STACK));
        addSlot(upgrade(target, CraneUnboxerEntity.SLOT_EJECTOR, 152, 47, CraneUpgradeItem.Kind.EJECTOR));
        playerInventory(inventory, 8, 103);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CraneUnboxerEntity unboxer
                ? unboxer.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CraneUnboxerEntity.INVENTORY_SIZE) {
            if (!moveItemStackTo(stack, CraneUnboxerEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, CraneUnboxerEntity.INVENTORY_SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
