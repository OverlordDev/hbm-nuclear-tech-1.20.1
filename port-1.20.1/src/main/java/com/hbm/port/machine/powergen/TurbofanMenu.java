package com.hbm.port.machine.powergen;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineTurbofan}. The five machine slots keep
 * the original coordinates: fluid container in/out at (17, 17)/(17, 53), the afterburner upgrade at
 * (98, 71), the battery at (143, 71) and the fluid identifier at (44, 71). The player inventory is
 * the original 176 x 203 layout at (8, 121) and (8, 179).
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 1,000,000 HE, 24,000 mB fuel and 24,000 mB
 * blood values are split into low/high 16-bit words. The original progress bar carried only the
 * afterburner level; the port also syncs the redstone-gated {@code wasOn} state and the
 * {@code showBlood} flag so the screen can draw its indicators.</p>
 */
public class TurbofanMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public TurbofanMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(TurbofanEntity.INVENTORY_SIZE), new SimpleContainerData(TurbofanEntity.DATA_COUNT));
    }

    public TurbofanMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(PowerGenRegistration.MACHINE_TURBOFAN_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, TurbofanEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, TurbofanEntity.DATA_COUNT);

        addSlot(new Slot(container, TurbofanEntity.SLOT_FLUID_IN, 17, 17));
        addSlot(new Slot(container, TurbofanEntity.SLOT_FLUID_OUT, 17, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, TurbofanEntity.SLOT_UPGRADE, 98, 71));
        addSlot(new Slot(container, TurbofanEntity.SLOT_BATTERY, 143, 71));
        addSlot(new Slot(container, TurbofanEntity.SLOT_FLUID_ID, 44, 71));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 121 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 179));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(TurbofanEntity.DATA_POWER_HIGH) << 16) | (data.get(TurbofanEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public int tankFill() {
        return (data.get(TurbofanEntity.DATA_FILL_HIGH) << 16) | (data.get(TurbofanEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int tankCapacity() { return TurbofanEntity.TANK_CAPACITY; }
    public int tankTypeId() { return data.get(TurbofanEntity.DATA_TANK_TYPE); }
    public int bloodFill() { return (data.get(TurbofanEntity.DATA_BLOOD_HIGH) << 16) | (data.get(TurbofanEntity.DATA_BLOOD_LOW) & 0xFFFF); }
    public int bloodCapacity() { return TurbofanEntity.BLOOD_CAPACITY; }
    public int afterburner() { return data.get(TurbofanEntity.DATA_AFTERBURNER); }
    public boolean wasOn() { return data.get(TurbofanEntity.DATA_WAS_ON) != 0; }
    public boolean showBlood() { return data.get(TurbofanEntity.DATA_SHOW_BLOOD) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof TurbofanEntity turbofan ? turbofan.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < TurbofanEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, TurbofanEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, TurbofanEntity.SLOT_FLUID_ID, TurbofanEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, TurbofanEntity.SLOT_UPGRADE, TurbofanEntity.SLOT_UPGRADE + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, TurbofanEntity.SLOT_FLUID_IN, TurbofanEntity.SLOT_FLUID_IN + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
