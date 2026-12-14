package com.hbm.port.machine.excavator;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineExcavator}. All slot coordinates are
 * the original ones on the 242 x 204 GUI: battery (220, 72), fluid identifier (202, 72), the three
 * upgrade slots (136/154/172, 75), the nine take-only output slots in a 3 x 3 grid starting at
 * (136, 5), the player rows at (41, 122) and the hotbar at (41, 180).
 *
 * <p>{@code SlotTakeOnly} becomes a slot whose {@code mayPlace} is always false. The original
 * {@code transferStackInSlot} sends batteries to slot 0, identifiers to slot 1, upgrades to slots
 * 2..3 only {@code (mergeItemStack(stack, 2, 4, false))} and drill bits to slot 4; that quirk is
 * kept, so the third upgrade slot is only reachable by hand, exactly like the original.</p>
 *
 * <p>The original {@code NBTControlPacket} toggles are replaced by the menu button channel;
 * {@link #clickMenuButton(Player, int)} forwards ids 0..4 to {@link ExcavatorEntity#toggle(int)}.
 * {@link ContainerData} syncs as shorts, so power and consumption are split into 15-bit words.</p>
 */
public class ExcavatorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ExcavatorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ExcavatorEntity.INVENTORY_SIZE),
                new SimpleContainerData(ExcavatorEntity.DATA_COUNT));
    }

    public ExcavatorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ExcavatorRegistration.MACHINE_EXCAVATOR_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, ExcavatorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ExcavatorEntity.DATA_COUNT);

        addSlot(new Slot(container, ExcavatorEntity.SLOT_BATTERY, 220, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
        });
        addSlot(new Slot(container, ExcavatorEntity.SLOT_FLUID_ID, 202, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        for (int i = 0; i < 3; i++) {
            int slot = ExcavatorEntity.SLOT_UPGRADE_A + i;
            addSlot(new Slot(container, slot, 136 + i * 18, 75) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof MachineUpgradeItem
                            || (slot == ExcavatorEntity.SLOT_DRILL && stack.getItem() instanceof ItemDrillbit);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, ExcavatorEntity.SLOT_BUFFER_FIRST + col + row * 3,
                        136 + col * 18, 5 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 41 + col * 18, 122 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 41 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() {
        return ShortSync.join(this.data.get(ExcavatorEntity.DATA_POWER_LOW), this.data.get(ExcavatorEntity.DATA_POWER_HIGH));
    }

    public long consumption() {
        return ShortSync.join(this.data.get(ExcavatorEntity.DATA_CONSUMPTION_LOW), this.data.get(ExcavatorEntity.DATA_CONSUMPTION_HIGH));
    }

    public long maxPower() { return ExcavatorEntity.MAX_POWER; }
    public int tankFill() { return this.data.get(ExcavatorEntity.DATA_TANK_FILL); }
    public int tankTypeId() { return this.data.get(ExcavatorEntity.DATA_TANK_TYPE); }
    public int tankCapacity() { return ExcavatorEntity.TANK_CAPACITY; }
    public int flags() { return this.data.get(ExcavatorEntity.DATA_FLAGS); }
    public int targetDepth() { return this.data.get(ExcavatorEntity.DATA_TARGET_DEPTH); }
    public int chuteTimer() { return this.data.get(ExcavatorEntity.DATA_CHUTE_TIMER); }

    public boolean flag(int mask) { return (this.flags() & mask) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ExcavatorEntity excavator
                ? excavator.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof ExcavatorEntity excavator) || !excavator.stillValid(player)) return false;
        return excavator.toggle(id);
    }

    /** {@code ContainerMachineExcavator.transferStackInSlot}, including the 2..3 upgrade range. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < ExcavatorEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, ExcavatorEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof IBatteryItem) {
            if (!this.moveItemStackTo(stack, ExcavatorEntity.SLOT_BATTERY, ExcavatorEntity.SLOT_BATTERY + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, ExcavatorEntity.SLOT_FLUID_ID, ExcavatorEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ExcavatorEntity.SLOT_UPGRADE_A, ExcavatorEntity.SLOT_UPGRADE_B + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemDrillbit) {
            if (!this.moveItemStackTo(stack, ExcavatorEntity.SLOT_DRILL, ExcavatorEntity.SLOT_DRILL + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
