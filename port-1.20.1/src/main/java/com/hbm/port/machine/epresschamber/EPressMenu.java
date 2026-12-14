package com.hbm.port.machine.epresschamber;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ContainerMachineEPress}: 176 x 186, the battery at (152, 54), the stamp at
 * (19, 15), the input at (19, 51), the output at (79, 33) and the upgrade at (111, 32), the player
 * rows at (8, 104) and the hotbar at (8, 162).
 *
 * <p>{@code SlotCraftingOutput} becomes a slot that cannot be filled by hand, and the per-slot type
 * filters of {@code isItemValidForSlot} (stamp, battery, upgrade) are applied through
 * {@code mayPlace}. Power is a long and is split into two 15-bit words by {@link ShortSync}.</p>
 */
public class EPressMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public EPressMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(EPressEntity.INVENTORY_SIZE),
                new SimpleContainerData(EPressEntity.DATA_COUNT), null);
    }

    public EPressMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(EPressEntity.INVENTORY_SIZE),
                new SimpleContainerData(EPressEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public EPressMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private EPressMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(EPressChamberRegistration.EPRESS_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof EPressEntity press) target = press;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, EPressEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, EPressEntity.DATA_COUNT);

        addSlot(new Slot(target, EPressEntity.SLOT_BATTERY, 152, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });
        addSlot(new Slot(target, EPressEntity.SLOT_STAMP, 19, 15) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemStamp; }
        });
        addSlot(new Slot(target, EPressEntity.SLOT_INPUT, 19, 51));
        addSlot(new Slot(target, EPressEntity.SLOT_OUTPUT, 79, 33) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, EPressEntity.SLOT_UPGRADE, 111, 32) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 104 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 162));
        addDataSlots(data);
    }

    public long power() {
        return ShortSync.join(this.data.get(EPressEntity.DATA_POWER_LOW), this.data.get(EPressEntity.DATA_POWER_HIGH));
    }

    public int press() { return this.data.get(EPressEntity.DATA_PRESS); }

    /** The interpolated press head position; the server fallback is the raw press value. */
    public double renderPress() {
        return this.container instanceof EPressEntity press ? press.renderPress : this.press();
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof EPressEntity press ? press.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerMachineEPress.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= EPressEntity.SLOT_UPGRADE) {
            if (!this.moveItemStackTo(stack, EPressEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof IBatteryItem) {
            if (!this.moveItemStackTo(stack, EPressEntity.SLOT_BATTERY, EPressEntity.SLOT_BATTERY + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, EPressEntity.SLOT_UPGRADE, EPressEntity.SLOT_UPGRADE + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemStamp) {
            if (!this.moveItemStackTo(stack, EPressEntity.SLOT_STAMP, EPressEntity.SLOT_STAMP + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, EPressEntity.SLOT_INPUT, EPressEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
