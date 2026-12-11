package com.hbm.port.machine.flare;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineGasFlare}. The six machine slots keep
 * the original coordinates: battery at (143, 71), fluid container in/out at (17, 17)/(17, 53), the
 * fluid identifier at (35, 71) and the two upgrade slots at (80, 71)/(98, 71). Player inventory is
 * the original 176 x 203 layout at (8, 121) and (8, 179).
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 100,000 HE and 64,000 mB values are split
 * into low/high 16-bit words instead of being truncated.</p>
 *
 * <p>The two buttons replace the original {@code NBTControlPacket} payloads: id 0 is the flow
 * valve ({@code "valve"}), id 1 the ignition ({@code "dial"}). The server menu forwards them to
 * {@link FlareEntity#handleButton(int)}, which flips the same booleans as
 * {@code receiveControl}.</p>
 */
public class FlareMenu extends AbstractContainerMenu {
    public static final int BUTTON_VALVE = 0;
    public static final int BUTTON_IGNITION = 1;

    private final Container container;
    private final ContainerData data;

    public FlareMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FlareEntity.INVENTORY_SIZE), new SimpleContainerData(FlareEntity.DATA_COUNT));
    }

    public FlareMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FlareRegistration.MACHINE_FLARE_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, FlareEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, FlareEntity.DATA_COUNT);

        addSlot(new Slot(container, FlareEntity.SLOT_BATTERY, 143, 71));
        addSlot(new Slot(container, FlareEntity.SLOT_FLUID_IN, 17, 17));
        addSlot(new Slot(container, FlareEntity.SLOT_FLUID_OUT, 17, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, FlareEntity.SLOT_FLUID_ID, 35, 71));
        addSlot(new Slot(container, FlareEntity.SLOT_UPGRADE_1, 80, 71));
        addSlot(new Slot(container, FlareEntity.SLOT_UPGRADE_2, 98, 71));

        int offset = 37;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18 + offset));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142 + offset));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(FlareEntity.DATA_POWER_HIGH) << 16) | (data.get(FlareEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public int tankFill() {
        return (data.get(FlareEntity.DATA_FILL_HIGH) << 16) | (data.get(FlareEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int tankCapacity() { return FlareEntity.TANK_CAPACITY; }
    public int tankTypeId() { return data.get(FlareEntity.DATA_TANK_TYPE); }
    public boolean isOn() { return data.get(FlareEntity.DATA_IS_ON) != 0; }
    public boolean doesBurn() { return data.get(FlareEntity.DATA_DOES_BURN) != 0; }
    public boolean burning() { return data.get(FlareEntity.DATA_BURNING) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof FlareEntity flare ? flare.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof FlareEntity flare) || !flare.stillValid(player)) return false;
        return flare.handleButton(id);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < FlareEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, FlareEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, FlareEntity.SLOT_FLUID_ID, FlareEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, FlareEntity.SLOT_UPGRADE_1, FlareEntity.SLOT_UPGRADE_2 + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, FlareEntity.SLOT_FLUID_IN, FlareEntity.SLOT_FLUID_IN + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
